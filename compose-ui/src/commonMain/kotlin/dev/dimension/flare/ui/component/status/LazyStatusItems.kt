package dev.dimension.flare.ui.component.status

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.File
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.onEmpty
import dev.dimension.flare.common.onEndOfList
import dev.dimension.flare.common.onError
import dev.dimension.flare.common.onLoading
import dev.dimension.flare.common.onSuccess
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.AvatarScaleRole
import dev.dimension.flare.ui.component.ErrorContent
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.placeholder
import dev.dimension.flare.ui.component.platform.PlatformText
import dev.dimension.flare.ui.component.platform.PlatformTextStyle
import dev.dimension.flare.ui.component.scaledAvatarSize
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.contentPostOrNull
import dev.dimension.flare.ui.strings.ComposeUiString
import dev.dimension.flare.ui.strings.composeString
import dev.dimension.flare.ui.theme.PlatformContentColor
import dev.dimension.flare.ui.theme.PlatformTheme
import dev.dimension.flare.ui.theme.screenHorizontalPadding

public fun LazyStaggeredGridScope.status(
    pagingState: PagingState<UiTimelineV2>,
    detailStatusKey: MicroBlogKey? = null,
    onLoadGap: ((UiTimelineV2.Gap) -> Unit)? = null,
    dedupeGalleryImages: Boolean = false,
    hiddenGalleryKeys: Set<String> = emptySet(),
    emptyContent: (@Composable () -> Unit)? = null,
): Unit =
    with(pagingState) {
        onSuccess {
            // 第 3 项：画廊布局按图片链接去重，同一张图（同一组图）只保留最早发布的版本，
            // 后续转发/引用同图的帖子不再占格子。只在画廊布局下生效，其他布局保持原样。
            val keepIndices: List<Int> =
                if (dedupeGalleryImages) {
                    galleryDedupedIndices(this, hiddenGalleryKeys)
                } else {
                    List(itemCount) { it }
                }
            // 混合时间线里同一个帖子可能同时出现在多个源，stableItemKey 会撞车，
            // 因此给重复项追加「第几次出现」。注意不能用页内下标：时间线头部插入新内容后
            // 所有下标都会变，key 一变 Compose 就无法沿用 lastKnownFirstItemKey 保持阅读位置。
            val lazyKeys: List<String> =
                run {
                    val seen = HashMap<String, Int>(keepIndices.size)
                    keepIndices.map { index ->
                        val base = peek(index)?.lazyKey ?: "placeholder"
                        val occurrence = (seen[base] ?: 0) + 1
                        seen[base] = occurrence
                        if (occurrence == 1) base else "$base#$occurrence"
                    }
                }
            // 画廊布局的图片查看器需要能横切到上下帖子的图片：按当前画廊展示顺序把所有已加载帖子的图片拍平，
            // 记录每个格子对应图片在全局列表中的起始下标。
            val galleryPosts: List<UiTimelineV2.Post?> =
                keepIndices.map { index -> peek(index)?.contentPostOrNull() }
            val galleryEntries: List<Pair<dev.dimension.flare.ui.model.UiMedia, GalleryMediaPostRef>> =
                galleryPosts.flatMap { post ->
                    val ref = post?.let { GalleryMediaPostRef(it.statusKey, it.accountType) } ?: return@flatMap emptyList()
                    post.images.map { it to ref }
                }
            val galleryMedias: List<dev.dimension.flare.ui.model.UiMedia> =
                galleryEntries.map { it.first }
            val galleryPostRefs: List<GalleryMediaPostRef> =
                galleryEntries.map { it.second }
            val galleryStartIndices: List<Int?> =
                run {
                    var offset = 0
                    galleryPosts.map { post ->
                        val images = post?.images.orEmpty()
                        if (images.isEmpty()) {
                            null
                        } else {
                            offset.also { offset += images.size }
                        }
                    }
                }
            items(
                keepIndices.size,
                span = {
                    val source = keepIndices.getOrNull(it)?.let { index -> peek(index) }
                    if (source?.isPaginationGap == true) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane
                },
                key = { position -> lazyKeys.getOrNull(position) ?: "placeholder#$position" },
            ) { position ->
                val index = keepIndices.getOrNull(position) ?: position
                val original = get(index)
                val item =
                    if (original is UiTimelineV2.Gap && original.isPaginationGap && onLoadGap != null) {
                        original.copy(onActivate = { onLoadGap(original) })
                    } else {
                        original
                    }
                val mode = LocalEffectiveTimelineDisplayMode.current
                val itemModifier = item?.let { Modifier.testTag("timeline-item:${it.stableItemKey}") } ?: Modifier
                if (mode == TimelineDisplayMode.Gallery && item?.isPaginationGap != true) {
                    val galleryOpener = LocalGalleryMediaOpener.current
                    val startIndex = galleryStartIndices.getOrNull(position)
                    val mediaContext =
                        if (galleryOpener != null && startIndex != null) {
                            GalleryMediaContext(galleryMedias, galleryPostRefs, startIndex, galleryOpener)
                        } else {
                            null
                        }
                    GalleryTimelineItem(
                        item = item,
                        modifier = itemModifier,
                        placeholderVariant = index,
                        mediaContext = mediaContext,
                    )
                } else {
                    AdaptiveCard(
                        modifier = itemModifier,
//                    modifier =
//                        Modifier
//                            .animateItem(),
                        index = position,
                        totalCount = keepIndices.size,
                        respectTimelineMode = true,
                        content = {
                            StatusItem(
                                item,
                                detailStatusKey = detailStatusKey,
//                        modifier =
//                        Modifier
//                            .let {
//                                if (item != null) {
//                                    it.sharedBounds(
//                                        rememberSharedContentState(key = item.itemKey),
//                                        animatedVisibilityScope = this@AnimatedVisibilityScope,
//                                        // ANY transition will lead to the entire screen being animated to
//                                        // exit state after list -> detail -> go back -> scroll a little bit,
//                                        // I have no idea why, so just use None here
//                                        enter = EnterTransition.None,
//                                        exit = ExitTransition.None,
//                                        renderInOverlayDuringTransition = false,
//                                        placeHolderSize = SharedTransitionScope.PlaceHolderSize.animatedSize,
//                                    )
//                                } else {
//                                    it
//                                }
//                            }
//                            .background(MaterialTheme.colorScheme.background),
                            )
                        },
                    )
                }
            }
            appendStateUI(
                this@onSuccess,
                showEndOfList = detailStatusKey == null || itemCount == 0 || peek(0) !is UiTimelineV2.User,
            )
        }
        pagingError(pagingState)
        onLoading {
            statusLoadingPlaceholders(placeholderCount = GALLERY_LOADING_PLACEHOLDER_COUNT)
        }
        onEmpty {
            item(
                span = StaggeredGridItemSpan.FullLine,
            ) {
                if (emptyContent != null) {
                    emptyContent()
                } else {
                    ListEmptyView(
                        modifier =
                            Modifier
                                .fillMaxSize()
//                            .animateItem()
                                .clickable {
                                    refresh()
                                },
                    )
                }
            }
        }
    }

public fun <T : Any> LazyStaggeredGridScope.pagingError(state: PagingState<T>) {
    state.onError { error ->
        item(span = StaggeredGridItemSpan.FullLine) {
            OnError(modifier = Modifier.fillMaxSize(), error = error, onRetry = onRetry)
        }
    }
}

public fun LazyStaggeredGridScope.statusLoadingPlaceholders(placeholderCount: Int = 10) {
    items(placeholderCount) { index ->
        if (LocalEffectiveTimelineDisplayMode.current == TimelineDisplayMode.Gallery) {
            GalleryTimelineItem(item = null, placeholderVariant = index)
        } else {
            AdaptiveCard(
                index = index,
                totalCount = placeholderCount,
                respectTimelineMode = true,
                content = {
                    OnLoading()
                },
            )
        }
    }
}

public fun <T : Any> LazyStaggeredGridScope.appendStateUI(
    success: PagingState.Success<T>,
    showEndOfList: Boolean = true,
) {
    success.appendState
        .onError {
            item(
                span = StaggeredGridItemSpan.FullLine,
            ) {
                OnError(
//                            modifier = Modifier.animateItem(),
                    error = it,
                    onRetry = { success.retry() },
                )
            }
        }.onEndOfList {
            if (!showEndOfList) return@onEndOfList
            item(
                span = StaggeredGridItemSpan.FullLine,
            ) {
                Column(
                    modifier =
                        Modifier
//                                    .animateItem()
                            .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    PlatformText(
                        text = composeString(ComposeUiString.status_loadmore_end),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
}

@Composable
public fun ListEmptyView(
    modifier: Modifier = Modifier,
    text: String = composeString(ComposeUiString.status_empty),
    icon: ImageVector = FontAwesomeIcons.Solid.File,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FAIcon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
        )
        PlatformText(
            text = text,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun OnLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
    ) {
        StatusPlaceholder(
            modifier =
                Modifier
                    .padding(
                        start = StatusComponentDefaults.horizontalPadding,
                        top = StatusComponentDefaults.topPadding,
                        end = StatusComponentDefaults.horizontalPadding,
                        bottom = StatusComponentDefaults.postBottomPadding(showsActions = false),
                    ),
        )
    }
}

@Composable
private fun OnError(
    error: Throwable,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ErrorContent(
        error = error,
        onRetry = onRetry,
        modifier = modifier,
    )
}

@Composable
public fun StatusItem(
    item: UiTimelineV2?,
    modifier: Modifier = Modifier,
    detailStatusKey: MicroBlogKey? = null,
) {
    if (item == null) {
        Column(
            modifier =
                modifier.padding(
                    start = StatusComponentDefaults.horizontalPadding,
                    top = StatusComponentDefaults.topPadding,
                    end = StatusComponentDefaults.horizontalPadding,
                    bottom = StatusComponentDefaults.postBottomPadding(showsActions = false),
                ),
        ) {
            StatusPlaceholder()
        }
    } else {
        UiTimelineComponent(
            item = item,
            detailStatusKey = detailStatusKey,
            modifier = modifier,
        )
    }
}

@Composable
public fun StatusPlaceholder(modifier: Modifier = Modifier): Unit =
    CompositionLocalProvider(
        PlatformTextStyle provides PlatformTheme.typography.postBody,
        PlatformContentColor provides StatusComponentDefaults.contentColor,
    ) {
        Column(
            modifier = modifier,
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            UserPlaceholder(isPost = true)
            Spacer(modifier = Modifier.height(8.dp))
            PlatformText(
                text =
                    "Lorem ipsum dolor sit amet, consectetur adipiscing elit. Donec euismod, nisl eget ultricies" +
                        " ultrices, nisl nisl aliquet nisl, nec aliquam nisl nisl nec.",
                modifier =
                    Modifier
                        .placeholder(true),
            )
        }
    }

@Composable
public fun UserPlaceholder(
    modifier: Modifier = Modifier,
    isPost: Boolean = false,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(scaledAvatarSize(if (isPost) AvatarScaleRole.Post else AvatarScaleRole.Standard))
                    .clip(CircleShape)
                    .placeholder(true),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            PlatformText(
                text = "Placeholder",
                modifier =
                    Modifier
                        .placeholder(true),
            )
            Spacer(modifier = Modifier.height(4.dp))
            PlatformText(
                text = "username@Placeholder",
                style = profileHandleTextStyle(isPost),
                color = if (isPost) StatusComponentDefaults.secondaryColor else PlatformTheme.colorScheme.caption,
                modifier =
                    Modifier
                        .placeholder(true),
            )
        }
    }
}


/**
 * 混合时间线同一 status 可能同时来自多个账号，仅用 stableItemKey 会重复。
 * 这里只在 UI 层补账号维度，避免为一行 key 触发 shared 模块全量重编。
 */
internal val dev.dimension.flare.ui.model.UiTimelineV2.lazyKey: String
    get() = "$stableItemKey@$accountType"

// 画廊布局去重：以「图片链接集合」为指纹，同一指纹只保留发布时间最早的帖子。
// 只在画廊模式下由调用方按需启用；文字帖、分页占位不受影响。
private fun galleryDedupedIndices(
    state: PagingState.Success<UiTimelineV2>,
    hiddenKeys: Set<String> = emptySet(),
): List<Int> {
    if (state.itemCount == 0) return emptyList()
    val signatureByIndex = HashMap<Int, String>(state.itemCount)
    val timeByIndex = HashMap<Int, Long>(state.itemCount)
    for (index in 0 until state.itemCount) {
        val post = state.peek(index) as? UiTimelineV2.Post ?: continue
        val urls =
            post.images
                .filter { media ->
                    media is dev.dimension.flare.ui.model.UiMedia.Image ||
                        media is dev.dimension.flare.ui.model.UiMedia.Gif
        }.map { it.url }
        if (urls.isEmpty()) continue
        signatureByIndex[index] = urls.sorted().joinToString(separator = "|")
        timeByIndex[index] = post.createdAt.value.toEpochMilliseconds()
    }
    if (signatureByIndex.isEmpty()) return List(state.itemCount) { it }
    val keeper = HashMap<String, Int>(signatureByIndex.size)
    signatureByIndex.forEach { (index, signature) ->
        val current = keeper[signature]
        if (current == null || timeByIndex[index]!! < timeByIndex[current]!!) {
            keeper[signature] = index
        }
    }
    return (0 until state.itemCount).filter { index ->
        // 跨会话台账判定为重复的帖子（链接在更早的帖子里已出现过）直接不占格子。
        if (state.peek(index)?.stableItemKey?.let { it in hiddenKeys } == true) return@filter false
        val signature = signatureByIndex[index] ?: return@filter true
        keeper[signature] == index
    }
}
