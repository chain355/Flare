package dev.dimension.flare.data.datasource.vvo

import androidx.paging.ExperimentalPagingApi
import dev.dimension.flare.data.datasource.microblog.paging.CacheableRemoteLoader
import dev.dimension.flare.data.datasource.microblog.paging.PagingRequest
import dev.dimension.flare.data.datasource.microblog.paging.PagingResult
import dev.dimension.flare.data.network.vvo.VVOService
import dev.dimension.flare.data.network.vvo.model.Status
import dev.dimension.flare.data.platform.VVO_PLATFORM_ID
import dev.dimension.flare.data.repository.LoginExpiredException
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.render

/**
 * “搜索某用户发布过的微博”加载器。
 *
 * 微博 Web 端没有“uid + 关键词”的服务端搜索端点（参考 COBO 的实现方式），
 * 这里沿该用户的全部微博容器（107603<uid>）分页拉取，在本地按关键词过滤正文
 * （含转发的原文），单次加载最多合并 [MAX_CONTAINER_PAGES] 个容器页。
 *
 * 查询语法为 `from:<uid> <keyword>`，由个人主页右上角菜单预填。
 */
@OptIn(ExperimentalPagingApi::class)
internal class UserKeywordSearchRemoteMediator(
    private val service: VVOService,
    private val accountKey: MicroBlogKey,
    private val query: String,
) : CacheableRemoteLoader<UiTimelineV2> {
    private val uid: String
    private val keyword: String

    init {
        val rest = query.removePrefix("from:")
        val spaceIndex = rest.indexOfFirst { it == ' ' || it == '\t' }
        uid =
            if (spaceIndex == -1) {
                rest.trim()
            } else {
                rest.substring(0, spaceIndex).trim()
            }
        keyword =
            if (spaceIndex == -1) {
                ""
            } else {
                rest.substring(spaceIndex + 1).trim()
            }
    }

    override val pagingKey: String =
        buildString {
            append("user_keyword_search_")
            append(uid)
            append('_')
            append(keyword)
            append(accountKey.toString())
        }

    private var containerid: String? = null

    override suspend fun load(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        val config = service.config()
        if (config.data?.login != true) {
            throw LoginExpiredException(
                accountKey = accountKey,
                platformId = VVO_PLATFORM_ID,
            )
        }

        when (request) {
            is PagingRequest.Prepend -> {
                return PagingResult(
                    endOfPaginationReached = true,
                )
            }

            else -> {}
        }

        if (containerid == null) {
            containerid =
                service
                    .getContainerIndex(type = "uid", value = uid)
                    .data
                    ?.tabsInfo
                    ?.tabs
                    ?.firstOrNull { it.tabType == "weibo" }
                    ?.containerid
                    ?: "107603$uid"
        }

        var sinceId: String? = (request as? PagingRequest.Append)?.nextKey
        val seen = mutableSetOf<String>()
        val collected = mutableListOf<UiTimelineV2>()
        var endReached = false
        var iterations = 0

        while (iterations < MAX_CONTAINER_PAGES && collected.size < pageSize) {
            val response =
                service.getContainerIndex(
                    type = "uid",
                    value = uid,
                    containerId = containerid,
                    sinceId = sinceId,
                )
            val statuses =
                response.data
                    ?.cards
                    ?.flatMap { card -> listOfNotNull(card.mblog) + card.cardGroup?.mapNotNull { it.mblog }.orEmpty() }
                    .orEmpty()
            for (status in statuses) {
                if (!seen.add(status.id)) continue
                if (keyword.isBlank() || status.matches(keyword)) {
                    collected.add(status.render(accountKey))
                }
            }
            val next =
                response.data
                    ?.cardlistInfo
                    ?.sinceID
                    ?.toString()
                    ?.takeIf { it.isNotBlank() && it != "0" && it != sinceId }
            if (next == null) {
                endReached = true
                break
            }
            sinceId = next
            iterations++
        }

        return PagingResult(
            endOfPaginationReached = endReached,
            data = collected,
            nextKey = if (endReached) null else sinceId,
        )
    }

    private fun Status.matches(keyword: String): Boolean {
        if (text?.contains(keyword, ignoreCase = true) == true) return true
        val retweeted = retweetedStatus ?: return false
        return retweeted.text?.contains(keyword, ignoreCase = true) == true
    }

    private companion object {
        const val MAX_CONTAINER_PAGES = 5
    }
}
