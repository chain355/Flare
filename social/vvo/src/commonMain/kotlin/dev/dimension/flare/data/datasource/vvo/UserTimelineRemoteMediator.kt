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
import dev.dimension.flare.model.vvo
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.mapper.render

@OptIn(ExperimentalPagingApi::class)
internal class UserTimelineRemoteMediator(
    private val userKey: MicroBlogKey,
    private val service: VVOService,
    private val accountKey: MicroBlogKey,
    private val mediaOnly: Boolean,
) : CacheableRemoteLoader<UiTimelineV2> {
    override val pagingKey: String =
        buildString {
            append("user_timeline")
            if (mediaOnly) {
                append("_mediaOnly")
            }
            append(accountKey.toString())
            append(userKey.toString())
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

        if (mediaOnly) {
            return loadMediaTimeline(pageSize, request)
        }

        if (containerid == null) {
            containerid = resolveUserContainerid()
        }

        val response =
            when (request) {
                PagingRequest.Refresh -> {
                    service.getContainerIndex(
                        type = "uid",
                        value = userKey.id,
                        containerId = containerid,
                    )
                }

                is PagingRequest.Prepend -> {
                    return PagingResult(
                        endOfPaginationReached = true,
                    )
                }

                is PagingRequest.Append -> {
                    service.getContainerIndex(
                        type = "uid",
                        value = userKey.id,
                        containerId = containerid,
                        sinceId = request.nextKey,
                    )
                }
            }

        val data =
            response.data
                ?.cards
                ?.flatMap { card -> listOfNotNull(card.mblog) + card.cardGroup?.mapNotNull { it.mblog }.orEmpty() }
                .orEmpty()
                .map { it.render(accountKey) }

        return PagingResult(
            endOfPaginationReached = response.data?.cardlistInfo?.sinceID == null,
            data = data,
            nextKey =
                response.data
                    ?.cardlistInfo
                    ?.sinceID
                    ?.toString(),
        )
    }

    /**
     * 用户媒体时间线：沿用户全部微博容器（107603）分页，仅保留带图片或视频的微博，
     * 单次加载最多合并 [MEDIA_MAX_CONTAINER_PAGES] 个容器页，凑满 [pageSize] 或到头为止。
     */
    private suspend fun loadMediaTimeline(
        pageSize: Int,
        request: PagingRequest,
    ): PagingResult<UiTimelineV2> {
        if (request is PagingRequest.Prepend) {
            return PagingResult(
                endOfPaginationReached = true,
            )
        }

        if (containerid == null) {
            containerid = resolveUserContainerid()
        }

        var sinceId: String? = (request as? PagingRequest.Append)?.nextKey
        val seen = mutableSetOf<String>()
        val collected = mutableListOf<UiTimelineV2>()
        var endReached = false
        var iterations = 0

        while (iterations < MEDIA_MAX_CONTAINER_PAGES && collected.size < pageSize) {
            val response =
                service.getContainerIndex(
                    type = "uid",
                    value = userKey.id,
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
                if (status.hasMedia()) {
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

    private suspend fun resolveUserContainerid(): String? =
        service
            .getContainerIndex(type = "uid", value = userKey.id)
            .data
            ?.tabsInfo
            ?.tabs
            ?.firstOrNull {
                it.tabType == vvo
            }?.containerid

    private fun Status.hasMedia(): Boolean = (picsList?.size ?: 0) > 0 || pageInfo?.type == "video"

    private companion object {
        const val MEDIA_MAX_CONTAINER_PAGES = 5
    }
}
