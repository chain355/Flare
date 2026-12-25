package dev.dimension.flare.data.repository

import androidx.compose.runtime.Stable
import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.cache.model.DbGallerySeenImage
import dev.dimension.flare.data.database.cache.model.DbGallerySeenStatus
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.native.HiddenFromObjC

/**
 * 画廊布局的跨会话去重台账。
 *
 * 三套事实，分别挡住三类重复：
 * 1. 图片链接台账（时间）：记录每条静态图链接**最早**出现时所在帖子的发布时间。
 *    新发的帖子如果整组图都已在更早的帖子里出现过，直接不占格子。
 * 2. 图片链接台账（归属）：记录最早出现时那条帖子的 status。
 *    同一张图被**另一条帖子**再次搬运（画师几个月后重新发、别人转发/引用/换号发），
 *    即使两边时间完全相同也比得出来，不依赖时间差。
 * 3. 帖子台账：记录见过的 status（host/id）。
 *    平台原生转发（boost/repost）在画廊里展示的是被转发的原帖，时间还是原帖时间，
 *    靠时间比不出重复；但只要这条 status 以前出现过，就说明内容已经刷过了。
 *
 * 图片链接一律去掉尺寸类查询参数后再入账，避免 `?name=orig` / `?name=small` 这类变体
 * 导致同一张图被当成两条不同的链接（这是之前去重「时灵时不灵」的主要原因）。
 */
@Stable
@Single
@HiddenFromObjC
public class GallerySeenImageRepository internal constructor(
    private val cacheDatabase: CacheDatabase,
) {
    private val mutex = Mutex()

    /** 归一化链接 -> 最早出现记录。内存镜像，避免每次插入新页都把全量链接再查一遍。 */
    private val earliestSeen = HashMap<String, SeenImage>()

    /** 已经向数据库确认过的图片链接（无论有无记录）。 */
    private val knownUrls = HashSet<String>()

    /** status 台账键 -> 首次见到时间。 */
    private val seenStatuses = HashMap<String, Long>()

    /** 已经向数据库确认过的 status 键。 */
    private val knownStatuses = HashSet<String>()

    /** 本次进程里已经被判为隐藏的条目 key：一旦隐藏，本次会话内不再反复出现。 */
    private val dismissedKeys = HashSet<String>()

    /** 本次进程里已经在某个屏（时间线 tab）保留展示过的 status：换屏/被重推回来时直接隐藏。 */
    private val everKeptStatuses = HashSet<String>()

    /** 每块屏上一轮保留展示的 status 集合：同一屏内连续显示不抖动，换屏/被重推才会判重。 */
    private val keptByScreen = HashMap<String, Set<String>>()

    /** 上一次输出的诊断日志；内容一样就不重复写，避免把导出日志的缓冲挤爆。 */
    private var lastLog: String? = null

    /**
     * 返回本轮时间线里应当隐藏的条目 key（`UiTimelineV2.stableItemKey`）。
     * 只有在画廊布局下由调用方按需调用。
     *
     * @param screenKey 调用方屏/时间线 tab 的标识；用于区分「同屏连续展示」和「换屏/被重推回来」。
     */
    public suspend fun resolveHiddenKeys(
        items: List<UiTimelineV2>,
        screenKey: String = "",
    ): Set<String> =
        mutex.withLock {
            if (items.isEmpty()) return emptySet()
            val candidates = items.mapIndexedNotNull { index, item -> item.toCandidate(index) }
            if (candidates.isEmpty()) return emptySet()

            loadUnknown(candidates)
            // 进入本轮前的「已见过」快照（本轮 record 会往 seenStatuses 里加新内容，不能混用）。
            val seenBeforePass = HashSet<String>(seenStatuses.keys)
            val displayedHere = keptByScreen[screenKey].orEmpty()
            // 顶部附近出现了从没见过的新帖子：说明时间线被刷进了新内容，
            // 顶部这段里以前看过的旧帖就不再占格子。向下翻页（新内容在尾部）不触发。
            val freshCount = candidates.count { it.isFresh }
            val freshNearTop = candidates.any { it.isFresh && it.index < RESURFACE_WINDOW }
            val keptStatuses = HashSet<String>()
            val keptNow = HashSet<String>()
            val hidden = LinkedHashSet<String>()
            val reasons = HashMap<String, String>()
            val reasonCounts = LinkedHashMap<String, Int>()

            // 时间升序处理，保证同批里「先发布的留下、后转发的去掉」。
            candidates.sortedBy { it.createdAt }.forEach { candidate ->
                val reason =
                    duplicateReason(
                        candidate = candidate,
                        keptStatuses = keptStatuses,
                        seenBeforePass = seenBeforePass,
                        displayedHere = displayedHere,
                        freshNearTop = freshNearTop,
                    )
                if (reason != null) {
                    hidden += candidate.key
                    dismissedKeys += candidate.key
                    reasons[candidate.key] = reason
                    reasonCounts[reason] = (reasonCounts[reason] ?: 0) + 1
                } else {
                    candidate.statusKey?.let {
                        keptStatuses += it
                        keptNow += it
                        everKeptStatuses += it
                    }
                    record(candidate)
                }
            }
            keptByScreen[screenKey] = keptNow
            logDecision(candidates, hidden, reasons, reasonCounts, freshCount, freshNearTop, seenBeforePass)
            hidden
        }

    private val Candidate.isFresh: Boolean
        get() = statusKey != null && statusKey !in seenStatuses

    /** 判定一条候选为什么应当隐藏；返回 null 表示保留显示。 */
    private fun duplicateReason(
        candidate: Candidate,
        keptStatuses: Set<String>,
        seenBeforePass: Set<String>,
        displayedHere: Set<String>,
        freshNearTop: Boolean,
    ): String? {
        if (candidate.key in dismissedKeys) return "dismissed"
        val status = candidate.statusKey
        // 同一条 status 在一屏里出现多次（混合时间线多源、多个账号、转推与原帖同屏）
        // 只保留第一条，其余全部隐藏。
        if (status != null && status in keptStatuses) return "same_status"
        if (candidate.urls.isNotEmpty()) {
            val known = candidate.urls.map { earliestSeen[it] }
            if (known.none { it == null }) {
                val records = known.filterNotNull()
                val allOwned = records.all { it.owner != null }
                // 规则一：这组图当初就是这条 status 留下的（再次出现，不管这次是原帖还是转推、时间是否相同）。
                if (status != null && allOwned && records.all { it.owner == status }) return "seen_image"
                // 规则二：整组图都在更早（或同发布时间）的帖子里出现过。
                if (records.all { it.seenAt <= candidate.createdAt }) return "older_image"
                // 规则三：整组图都归属另一条 status（搬运 / 换号重发 / 转发包裹，时间相同也能拦住）。
                if (allOwned) return "other_owner"
            }
        }
        if (status != null && status in seenBeforePass) {
            // 规则四：顶部附近来了新内容，本屏正在展示的旧帖（顶部区域）让位，避免一直占着旧内容。
            if (freshNearTop && candidate.index < RESURFACE_WINDOW && status in displayedHere) return "resurface"
            // 规则五：以前见过（任一进程 / 任一屏 / 任意非画廊布局记录过），但本屏上一轮没在展示
            // —— 不管是重启后重新出现、换屏重推、还是换了账号被转推回来，一律隐藏。
            if (status !in displayedHere) {
                return if (candidate.isRepost) "repost_seen" else "seen_status"
            }
        }
        // 规则六：本进程别处展示过但状态台账意外没命中（兜底）。
        if (status != null && status !in displayedHere && status in everKeptStatuses) return "reappeared"
        return null
    }

    private fun logDecision(
        candidates: List<Candidate>,
        hidden: Set<String>,
        reasons: Map<String, String>,
        reasonCounts: Map<String, Int>,
        freshCount: Int,
        freshNearTop: Boolean,
        seenBeforePass: Set<String>,
    ) {
        val ordered = candidates.sortedBy { it.index }
        val detail =
            ordered.take(LOG_WINDOW).joinToString(separator = " ") { candidate ->
                val id = candidate.statusKey?.substringAfterLast('/') ?: "-"
                val reason = reasons[candidate.key]
                if (reason != null && candidate.key in hidden) {
                    "i${candidate.index}=hide/${reason}/${id}"
                } else {
                    val knownCount = candidate.urls.count { it in earliestSeen }
                    val flags = buildString {
                        if (candidate.isRepost) append("rep,")
                        if (candidate.urls.isNotEmpty()) append("img").append(knownCount).append('/').append(candidate.urls.size)
                    }
                    if (flags.isEmpty()) "i${candidate.index}=keep/${id}" else "i${candidate.index}=keep/${id}[$flags]"
                }
            }
        val counts =
            if (reasonCounts.isEmpty()) {
                "-"
            } else {
                reasonCounts.entries.joinToString(separator = ",") { "${it.key}=${it.value}" }
            }
        val line =
            "[gallery_dedupe] n=${candidates.size} fresh=$freshCount " +
                "freshNearTop=$freshNearTop seenBefore=${seenBeforePass.size} " +
                "hidden=${hidden.size} counts[$counts] | $detail"
        if (line == lastLog) return
        lastLog = line
        DebugLog.message(line)
    }

    private suspend fun record(candidate: Candidate) {
        val dao = cacheDatabase.gallerySeenImageDao()
        val now = Clock.System.now().toEpochMilliseconds()
        // 新的（或更早的）副本：把链接的最早时间往前压，后续更晚的转发都会被挡住。
        val pendingImages = ArrayList<DbGallerySeenImage>()
        candidate.urls.forEach { url ->
            val existing = earliestSeen[url]
            val replace =
                when {
                    existing == null -> true
                    candidate.createdAt < existing.seenAt -> true
                    // 老数据没记归属，这里补上，规则二才能生效。
                    existing.owner == null && candidate.statusKey != null -> true
                    else -> false
                }
            if (replace) {
                val seen =
                    SeenImage(
                        seenAt = minOf(existing?.seenAt ?: Long.MAX_VALUE, candidate.createdAt),
                        owner = candidate.statusKey ?: existing?.owner,
                        recordedAt = now,
                    )
                earliestSeen[url] = seen
                pendingImages +=
                    DbGallerySeenImage(
                        url = url,
                        firstSeenAt = seen.seenAt,
                        ownerStatusKey = seen.owner,
                        recordedAt = now,
                    )
            }
        }
        if (pendingImages.isNotEmpty()) {
            dao.upsertAll(pendingImages)
        }

        val statusKey = candidate.statusKey ?: return
        val seenAt = seenStatuses[statusKey]
        if (seenAt == null) {
            seenStatuses[statusKey] = candidate.createdAt
            knownStatuses += statusKey
            cacheDatabase.gallerySeenStatusDao().upsertAll(
                listOf(DbGallerySeenStatus(statusKey = statusKey, firstSeenAt = candidate.createdAt)),
            )
        }
    }

    private suspend fun loadUnknown(candidates: List<Candidate>) {
        val unknownUrls =
            candidates
                .flatMap { it.urls }
                .filterNot { it in knownUrls }
                .distinct()
        if (unknownUrls.isNotEmpty()) {
            val dao = cacheDatabase.gallerySeenImageDao()
            unknownUrls.chunked(400).forEach { chunk ->
                dao.getFirstSeenAt(chunk).forEach { row ->
                    earliestSeen[row.url] =
                        SeenImage(
                            seenAt = row.firstSeenAt,
                            owner = row.ownerStatusKey,
                            recordedAt = row.recordedAt,
                        )
                }
                knownUrls += chunk
            }
        }
        val unknownStatuses =
            candidates
                .mapNotNull { it.statusKey }
                .filterNot { it in knownStatuses }
                .distinct()
        if (unknownStatuses.isNotEmpty()) {
            val dao = cacheDatabase.gallerySeenStatusDao()
            unknownStatuses.chunked(400).forEach { chunk ->
                dao.getFirstSeenAt(chunk).forEach { row ->
                    seenStatuses[row.statusKey] = row.firstSeenAt
                }
                knownStatuses += chunk
            }
        }
    }

    /** 清空台账。 */
    public suspend fun clear(): Unit =
        mutex.withLock {
            cacheDatabase.gallerySeenImageDao().clearAll()
            cacheDatabase.gallerySeenStatusDao().clearAll()
            earliestSeen.clear()
            knownUrls.clear()
            seenStatuses.clear()
            knownStatuses.clear()
            dismissedKeys.clear()
            everKeptStatuses.clear()
            keptByScreen.clear()
            lastLog = null
        }

    private fun UiTimelineV2.toCandidate(index: Int): Candidate? =
        when (this) {
            is UiTimelineV2.Post ->
                Candidate(
                    index = index,
                    key = stableItemKey,
                    urls = images.staticImageUrls(),
                    createdAt = createdAt.value.toEpochMilliseconds(),
                    statusKey = statusKey.ledgerKey(),
                    isRepost = false,
                )
            is UiTimelineV2.TimelinePostItem -> {
                val reposted = presentation.repost
                val display = reposted ?: post
                Candidate(
                    index = index,
                    key = stableItemKey,
                    urls = display.images.staticImageUrls(),
                    createdAt = display.createdAt.value.toEpochMilliseconds(),
                    statusKey = display.statusKey.ledgerKey(),
                    isRepost = reposted != null,
                )
            }
            else -> null
        }

    private fun List<UiMedia>.staticImageUrls(): List<String> =
        mapNotNull { media ->
            when (media) {
                is UiMedia.Image -> media.url
                is UiMedia.Gif -> media.url
                else -> null
            }
        }.map { it.normalizeUrl() }.distinct()

    /**
     * 归一化图片链接：只保留「这张图是谁」的部分。
     *
     * 去掉 `#` 片段；只去掉**尺寸类**查询参数（`name`、`format`、`w`、`h`、`q`、`quality`、
     * `size`、`width`、`height`、`dpr`、`fit`、`resize`、`x-oss-process`），
     * 其他查询参数原样保留，避免把 `?id=123` 这种真正区分资源的链接误合并。
     */
    private fun String.normalizeUrl(): String {
        val hashless = substringBefore('#')
        val index = hashless.indexOf('?')
        if (index < 0) return hashless
        val path = hashless.substring(0, index)
        val query = hashless.substring(index + 1)
        if (query.isEmpty()) return path
        val kept =
            query
                .split('&')
                .filter { pair ->
                    val rawKey = pair.substringBefore('=')
                    val key = if (rawKey.startsWith("amp;")) rawKey.removePrefix("amp;") else rawKey
                    key.lowercase() !in SIZE_QUERY_KEYS
                }
        return if (kept.isEmpty()) path else "$path?${kept.joinToString("&")}"
    }

    private fun MicroBlogKey.ledgerKey(): String = "$host/$id"

    private data class SeenImage(
        val seenAt: Long,
        val owner: String?,
        val recordedAt: Long,
    )

    private data class Candidate(
        val index: Int,
        val key: String,
        val urls: List<String>,
        val createdAt: Long,
        val statusKey: String?,
        val isRepost: Boolean,
    )

    private companion object {
        /** 规则四只作用于最靠前的这些条目，避免滚到历史内容时被一刀切。 */
        const val RESURFACE_WINDOW = 30

        /** 诊断日志里记录最靠前的这些条目的判定结果。 */
        const val LOG_WINDOW = 14

        /** 纯展示用的尺寸/格式类查询参数，不参与图片身份判定。 */
        val SIZE_QUERY_KEYS =
            setOf(
                "name",
                "format",
                "w",
                "h",
                "q",
                "quality",
                "size",
                "width",
                "height",
                "dpr",
                "fit",
                "resize",
                "x-oss-process",
            )
    }
}