@file:OptIn(kotlin.concurrent.atomics.ExperimentalAtomicApi::class)

package dev.dimension.flare.ui.presenter.home

import androidx.datastore.core.DataStore
import dev.dimension.flare.data.datastore.model.HomeTimelinePosition
import dev.dimension.flare.data.repository.DebugLog
import dev.dimension.flare.data.datastore.model.HomeTimelinePreferences
import dev.dimension.flare.ui.model.TimelineReadingPosition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.concurrent.atomics.AtomicReference
import kotlin.time.Clock

/** UI coordinates only. Cache paging and native stable-key anchoring own the list. */
internal class TimelineViewport(
    private val preferences: DataStore<HomeTimelinePreferences>,
    private val sourceKey: String,
    private val tabId: String,
    private val appScope: CoroutineScope,
    private val canSave: suspend () -> Boolean = { true },
) {
    private val mutableTarget = MutableStateFlow<TimelineReadingPosition?>(null)
    private val mutableHasNewContent = MutableStateFlow(false)
    private val mutableIsAtLatest = MutableStateFlow(true)
    val target = mutableTarget.asStateFlow()
    val hasNewContent = mutableHasNewContent.asStateFlow()
    val isAtLatest = mutableIsAtLatest.asStateFlow()
    private val restored = CompletableDeferred<Unit>()
    private val currentPosition = AtomicReference<TimelineReadingPosition?>(null)
    private var current: TimelineReadingPosition?
        get() = currentPosition.load()
        set(value) {
            currentPosition.store(value)
        }
    private var headKey: String? = null
    private var dirtyAt = 0L
    private var savedAt = 0L
    private var active = true
    private var initialized = false
    private var lastSkipLoggedIndex = Int.MIN_VALUE

    val isRestorationPending: Boolean
        get() = !restored.isCompleted

    suspend fun peekSavedPosition(): TimelineReadingPosition? {
        if (restored.isCompleted) return null
        target.value?.let { return it }
        return try {
            readSavedPosition()?.position
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    suspend fun restore() {
        if (initialized) return
        try {
            val persisted = preferences.data.first().positions[tabId]
            // 分页源 key（loader.pagingKey）会随混合时间轴子项/插件状态变化，
            // 之前要求 sourceKey 完全相等，一变就把书签判为无效、直接回顶。
            // 书签本身已按 tabId 存档，这里只校验数值有效性。
            val saved =
                persisted?.takeIf {
                    it.position.index >= 0 && it.position.offset.isFinite()
                }
            DebugLog.message(
                "[home_pos] restore tab=$tabId saved=${persisted?.position?.index}@" +
                    "${persisted?.position?.offset} savedSource=${persisted?.sourceKey?.take(40)} " +
                    "currentSource=${sourceKey.take(40)} accept=${saved != null} " +
                    "sourceMatch=${persisted?.sourceKey == sourceKey}",
            )
            if (initialized) return
            current = saved?.position ?: TimelineReadingPosition(0, 0.0)
            mutableTarget.value = current
            DebugLog.message("[home_pos] restore target=${current?.index}@${current?.offset}")
            dirtyAt = saved?.updatedAt ?: 0
            savedAt = dirtyAt
            mutableIsAtLatest.value = current?.index?.let { it == 0 } ?: true
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            error.printStackTrace()
            if (!initialized) {
                current = TimelineReadingPosition(0, 0.0)
                mutableTarget.value = current
            }
        } finally {
            initialized = true
        }
    }

    private suspend fun readSavedPosition(): HomeTimelinePosition? =
        preferences.data
            .first()
            .positions[tabId]
            ?.takeIf {
                it.sourceKey == sourceKey && it.position.index >= 0 && it.position.offset.isFinite()
            }

    suspend fun awaitRestoration() = restored.await()

    /** Returns the ordinary paging index to access while filling a local prefix. */
    fun cacheChanged(
        keys: List<String>,
        endOfCache: Boolean,
        firstPostKey: String? = keys.firstOrNull(),
    ): Int? {
        val first = firstPostKey
        val previous = headKey
        if (previous != null && first != previous && previous in keys) mutableHasNewContent.value = true
        headKey = first
        val pending = target.value ?: return null
        val index = pending.itemKey?.let(keys::indexOf) ?: pending.index
        if (index in keys.indices) return null
        if (!endOfCache) return keys.lastIndex.takeIf { it >= 0 }
        // Restore only from local history, falling back to the saved index and then the top.
        val fallback = if (pending.index in keys.indices) pending.copy(itemKey = null) else TimelineReadingPosition(0, 0.0)
        DebugLog.message(
            "[home_pos] cacheChanged fallback pending=${pending.index} keys=${keys.size} endOfCache=$endOfCache " +
                "-> ${fallback.index}",
        )
        mutableTarget.value = fallback
        current = fallback
        dirtyAt = nextPositionTime()
        mutableIsAtLatest.value = fallback.index == 0
        if (keys.isEmpty()) restorationFinished(target.value)
        return null
    }

    fun viewportChanged(
        index: Int,
        offset: Double,
        itemKey: String? = null,
    ) {
        if (index < 0 || !offset.isFinite() || !initialized || target.value != null) {
            if (index != lastSkipLoggedIndex) {
                lastSkipLoggedIndex = index
                DebugLog.message(
                    "[home_pos] viewport skip index=$index init=$initialized target=${target.value?.index}",
                )
            }
            return
        }
        val position = TimelineReadingPosition(index, offset, itemKey)
        if (current?.index != index) DebugLog.message("[home_pos] viewport record index=$index")
        if (current != null && current != position) dirtyAt = nextPositionTime()
        current = position
        mutableIsAtLatest.value = index == 0
        if (index == 0) mutableHasNewContent.value = false
    }

    fun positionChanged(
        index: Int,
        offset: Double,
        itemKey: String? = null,
    ) {
        if (index < 0 || !offset.isFinite()) return
        cancelRestoration()
        viewportChanged(index, offset, itemKey)
        dirtyAt = nextPositionTime()
    }

    fun cancelRestoration() {
        initialized = true
        if (target.value != null) current = null
        mutableTarget.value = null
        restored.complete(Unit)
    }

    fun deactivate() {
        // 选项卡切走时页面可能先从组合里移除，随后 presenter 才被释放；
        // 必须在置为 inactive 之前把当前浏览位置提交出去，否则冷启动读不到该选项卡的位置。
        savePosition()
        active = false
    }

    fun restorationFinished(expected: TimelineReadingPosition?) {
        if (target.value !== expected) return
        DebugLog.message("[home_pos] restorationFinished expected=${expected?.index}")
        current = expected ?: current
        mutableTarget.value = null
        restored.complete(Unit)
    }

    fun restoreCurrentPosition() {
        DebugLog.message("[home_pos] restoreCurrentPosition current=${current?.index} target=${target.value?.index}")
        if (target.value == null) mutableTarget.value = current
    }

    private fun persist(
        position: TimelineReadingPosition,
        timestamp: Long,
    ) {
        DebugLog.message("[home_pos] save tab=$tabId index=${position.index}@${position.offset}")
        appScope.launch {
            try {
                preferences.updateData { previous ->
                    if (!canSave() || (previous.positions[tabId]?.updatedAt ?: 0) > timestamp) {
                        previous
                    } else {
                        previous.copy(positions = previous.positions + (tabId to HomeTimelinePosition(sourceKey, position, timestamp)))
                    }
                }
                savedAt = maxOf(savedAt, timestamp)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                error.printStackTrace()
            }
        }
    }

    fun savePosition() {
        if (!active) {
            DebugLog.message("[home_pos] save skip: inactive tab=$tabId current=${current?.index}")
            return
        }
        if (target.value != null) {
            // 恢复进行中采样到的位置都是中间态（通常是 0），但直接跳过会让书签永远停在旧值，
            // 一旦旧值是 0 就再也回不来。此时应把「恢复目标」当作上次已知位置落盘。
            val pending = target.value ?: return
            DebugLog.message(
                "[home_pos] save target-fallback tab=$tabId target=${pending.index} current=${current?.index}",
            )
            persist(pending, nextPositionTime())
            return
        }
        val position = current ?: return
        if (dirtyAt <= savedAt) return
        // 捕获调用时的有效状态：deactivate() 会先 savePosition() 再置 inactive，
        // 异步写盘时不能因为 active 已变 false 就把刚保存的位置丢掉。
        persist(position, dirtyAt)
    }

    fun showLatest() {
        DebugLog.message("[home_pos] showLatest (from=${current?.index})")
        initialized = true
        mutableTarget.value = TimelineReadingPosition(0, 0.0)
        current = target.value
        dirtyAt = nextPositionTime()
        mutableHasNewContent.value = false
        mutableIsAtLatest.value = true
    }

    fun positionIndex(keys: List<String?>): Int? {
        val position = target.value ?: current ?: return null
        position.itemKey
            ?.let { key -> keys.indexOfFirst { it == key } }
            ?.takeIf { it in keys.indices }
            ?.let { return it }
        return position.index.takeIf { it in keys.indices }
    }
}

private val positionTime = kotlin.concurrent.atomics.AtomicLong(0)

private fun nextPositionTime(): Long {
    while (true) {
        val previous = positionTime.load()
        val next = maxOf(previous + 1, Clock.System.now().toEpochMilliseconds() * 1000)
        if (positionTime.compareAndSet(previous, next)) return next
    }
}
