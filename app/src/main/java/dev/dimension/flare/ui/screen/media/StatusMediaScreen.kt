package dev.dimension.flare.ui.screen.media

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.itos.coui.slider.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import com.itos.coui.backdrop.drawCouiBackdrop
import androidx.compose.ui.geometry.Offset
import dev.dimension.flare.ui.component.platform.couiMenuTouchAnchor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.couiMenuAnchor
import androidx.compose.ui.window.DialogWindowProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.window.core.layout.WindowSizeClass
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.LocalPlatformContext
import coil3.imageLoader
import coil3.memory.MemoryCache
import coil3.size.Size
import com.itos.coui.backdrop.couiBackdrop
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Backward
import compose.icons.fontawesomeicons.solid.Check
import compose.icons.fontawesomeicons.solid.CircleInfo
import compose.icons.fontawesomeicons.solid.Compress
import compose.icons.fontawesomeicons.solid.Copy
import compose.icons.fontawesomeicons.solid.Download
import compose.icons.fontawesomeicons.solid.Expand
import compose.icons.fontawesomeicons.solid.Forward
import compose.icons.fontawesomeicons.solid.Ellipsis
import compose.icons.fontawesomeicons.solid.GaugeHigh
import compose.icons.fontawesomeicons.solid.Image
import compose.icons.fontawesomeicons.solid.Images
import compose.icons.fontawesomeicons.solid.Language
import compose.icons.fontawesomeicons.solid.Pause
import compose.icons.fontawesomeicons.solid.Play
import compose.icons.fontawesomeicons.solid.ShareNodes
import compose.icons.fontawesomeicons.solid.Xmark
import dev.dimension.flare.R
import dev.dimension.flare.common.AndroidDownloadManager
import dev.dimension.flare.common.MediaFileNamePolicy
import dev.dimension.flare.common.shareImageMedia
import dev.dimension.flare.data.datastore.model.VideoPlaybackSpeed
import dev.dimension.flare.data.model.PostActionStyle
import dev.dimension.flare.data.datasource.microblog.ActionMenu
import dev.dimension.flare.data.datasource.microblog.PostActionFamily
import dev.dimension.flare.data.model.ProxyRef
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.CouiBottomSheet as ModalBottomSheet
import dev.dimension.flare.ui.component.CouiGlowIconButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.Media3VideoCacheManager
import dev.dimension.flare.ui.component.MediaViewerPlayback
import dev.dimension.flare.ui.component.MediaViewerSelection
import dev.dimension.flare.ui.component.SurfaceBindingManager
import dev.dimension.flare.ui.component.UgoiraPlayer
import dev.dimension.flare.ui.component.VideoPlayer
import dev.dimension.flare.ui.component.accessibleDescription
import dev.dimension.flare.ui.component.onMediaDownloadProgress
import dev.dimension.flare.ui.component.placeholder
import dev.dimension.flare.ui.component.rememberMediaImageRequest
import dev.dimension.flare.ui.component.status.CommonStatusComponent
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.component.status.LocalStatusBackgroundColor
import dev.dimension.flare.ui.component.status.StatusComponentDefaults
import dev.dimension.flare.ui.component.status.hasVisiblePostActions
import dev.dimension.flare.ui.humanizer.humanize
import dev.dimension.flare.ui.model.ClickEvent
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.route.DeeplinkRoute
import dev.dimension.flare.ui.route.Route
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.asTimelinePostItem
import dev.dimension.flare.ui.model.contentPostOrNull
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.component.NetworkImage
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.media.ImageTranslationPresenter
import dev.dimension.flare.ui.presenter.media.VideoPlaybackSettingsPresenter
import dev.dimension.flare.ui.presenter.status.StatusPresenter
import dev.dimension.flare.ui.screen.settings.imageTranslationText
import dev.dimension.flare.ui.theme.FlareTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.saket.telephoto.ExperimentalTelephotoApi
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.Viewport
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.spatial.CoordinateSpace
import me.saket.telephoto.zoomable.zoomable
import moe.tlaster.precompose.molecule.producePresenter
import moe.tlaster.swiper.Swiper
import moe.tlaster.swiper.rememberSwiperState
import org.koin.compose.koinInject
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset

private fun ActionMenu.flattenItems(): List<ActionMenu.Item> =
    when (this) {
        is ActionMenu.Item -> listOf(this)
        is ActionMenu.Group -> actions.flatMap { it.flattenItems() }
        ActionMenu.Divider -> emptyList()
    }

/**
 * 查看器里的「分享卡片」必须复用长按帖子操作菜单里的分享面板：
 * 从帖子 actions 中取出 Share 项，解析它自己的 ShareSheet 深链参数，
 * 再走同一条 [Route.Status.ShareSheet] 路由，交互和模糊材质才会完全一致。
 */
internal fun UiTimelineV2.Post.shareSheetRoute(): Route.Status.ShareSheet {
    val shareItem =
        actions
            .flatMap { it.flattenItems() }
            .firstOrNull { it.actionFamily == PostActionFamily.Share }
    val deeplink =
        (shareItem?.clickEvent as? ClickEvent.Deeplink)
            ?.url
            ?.let(DeeplinkRoute::parse) as? DeeplinkRoute.Status.ShareSheet
    return Route.Status.ShareSheet(
        statusKey = deeplink?.statusKey ?: statusKey,
        accountType = deeplink?.accountType ?: accountType,
        shareUrl = deeplink?.shareUrl.orEmpty(),
        fxShareUrl = deeplink?.fxShareUrl,
        fixvxShareUrl = deeplink?.fixvxShareUrl,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalPermissionsApi::class,
)
@Composable
internal fun StatusMediaScreen(
    statusKey: MicroBlogKey,
    accountType: AccountType,
    index: Int,
    preview: String?,
    preferVideo: Boolean = false,
    onDismiss: () -> Unit,
    navigate: (Route) -> Unit,
    toAltText: (UiMedia) -> Unit,
    uriHandler: UriHandler,
    surfaceBindingManager: SurfaceBindingManager = koinInject(),
) {
    val state by producePresenter {
        statusMediaPresenter(
            statusKey = statusKey,
            accountType = accountType,
            preferVideo = preferVideo,
        )
    }
    val status = state.status.takeSuccess()?.contentPostOrNull()
    MediaViewerScreen(
        medias = state.medias,
        initialIndex = index,
        previewProxy = ProxyRef.forAccountType(accountType),
        preview = preview,
        onDismiss = onDismiss,
        onShareCard = { post ->
            post.shareSheetRoute().let(navigate)
        },
        toAltText = toAltText,
        uriHandler = uriHandler,
        fileName = { media ->
            MediaFileNamePolicy.statusMediaFileName(
                statusKey = statusKey.toString(),
                userHandle = status?.user?.handle?.canonical ?: "unknown",
                media = media,
                mediaIndex =
                    state.medias
                        .takeSuccess()
                        ?.indexOf(media)
                        ?.coerceAtLeast(0)
                        ?: 0,
            )
        },
        fileNames = { medias ->
            MediaFileNamePolicy.statusMediaFileNames(
                statusKey = statusKey.toString(),
                userHandle = status?.user?.handle?.canonical ?: "unknown",
                medias = medias,
            )
        },
        status = status,
        quotes =
            state.status
                .takeSuccess()
                ?.asTimelinePostItem()
                ?.presentation
                ?.quotes ?: persistentListOf(),
        surfaceBindingManager = surfaceBindingManager,
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalPermissionsApi::class,
)
@Composable
internal fun MediaViewerScreen(
    medias: UiState<ImmutableList<UiMedia>>,
    initialIndex: Int,
    preview: String?,
    previewProxy: ProxyRef,
    onDismiss: () -> Unit,
    onShareCard: ((UiTimelineV2.Post) -> Unit)? = null,
    toAltText: (UiMedia) -> Unit,
    uriHandler: UriHandler,
    fileName: (UiMedia) -> String,
    fileNames: (List<UiMedia>) -> Map<String, UiMedia>,
    status: UiTimelineV2.Post? = null,
    quotes: ImmutableList<UiTimelineV2.Post> = persistentListOf(),
    pagePostRefs: ImmutableList<Route.Media.PostRef>? = null,
    surfaceBindingManager: SurfaceBindingManager = koinInject(),
) {
    val showPost = LocalGlobalAppearance.current.showPostInMediaViewer
    val view = LocalView.current
    LaunchedEffect(view) {
        // The background fades with the swipe; the window dim would linger until dismissal.
        (view.parent as? DialogWindowProvider)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val isBigScreen = currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND)
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val permissionState =
        rememberPermissionState(
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
        )
    val state by producePresenter(key = MEDIA_VIEWER_PRESENTER_KEY) {
        mediaViewerPresenter(initialIndex = initialIndex)
    }
    val translation by producePresenter("image_translation_viewer") {
        remember { ImageTranslationPresenter(pagePostRefs?.firstOrNull()?.accountType ?: status?.accountType) }.invoke()
    }

    fun translatedFileName(
        media: UiMedia,
        originalName: String,
    ): String {
        val displayed = translation.displayed(media)
        return if (displayed.url ==
            media.url
        ) {
            originalName
        } else {
            originalName.substringBeforeLast('.') + "_" +
                dev.dimension.flare.common.MediaFileNamePolicy
                    .rawMediaFileName(displayed)
        }
    }
    val saveMedia: (UiMedia) -> Unit = { media ->
        state.save(
            data =
                dev.dimension.flare.common
                    .prepareImageTranslationExport(translation.displayed(media), context.cacheDir),
            fileName = translatedFileName(media, fileName(media)),
            context = context.applicationContext,
        )
    }
    val saveAllMedia: (List<UiMedia>) -> Unit = { media ->
        state.saveAll(
            media =
                fileNames(media)
                    .map { (name, original) ->
                        translatedFileName(original, name) to
                            dev.dimension.flare.common
                                .prepareImageTranslationExport(translation.displayed(original), context.cacheDir)
                    }.toMap(),
            context = context.applicationContext,
        )
    }
    val shareMedia: (UiMedia) -> Unit = { media ->
        state.shareMedia(
            data =
                dev.dimension.flare.common
                    .prepareImageTranslationExport(translation.displayed(media), context.cacheDir),
            fileName = translatedFileName(media, fileName(media)),
            context = context,
        )
    }
    val pagerState =
        rememberPagerState(
            initialPage = initialIndex,
            pageCount = {
                when (val mediaState = medias) {
                    is UiState.Error -> 1
                    is UiState.Loading -> 1
                    is UiState.Success -> mediaState.data.size.coerceAtLeast(1)
                }
            },
        )
    val currentPostRef = pagePostRefs?.getOrNull(pagerState.currentPage)
    val pageStatus = rememberViewerPostStatus(currentPostRef)
    val usePagePost = pagePostRefs != null && currentPostRef != null
    val currentStatus = if (usePagePost) pageStatus?.takeSuccess()?.contentPostOrNull() else status
    val currentPostMedias =
        if (usePagePost) {
            currentStatus?.images.orEmpty()
        } else {
            medias.takeSuccess().orEmpty()
        }
    val currentQuotes =
        if (usePagePost) {
            pageStatus
                ?.takeSuccess()
                ?.asTimelinePostItem()
                ?.presentation
                ?.quotes ?: persistentListOf()
        } else {
            quotes
        }
    val playbackSettings = remember { VideoPlaybackSettingsPresenter() }.invoke()
    var isFastPlayback by remember { mutableStateOf(false) }
    // 新版查看器：不再使用顶部右侧按钮和底部抽屉，所有操作集中到底部 COUI 悬浮栏。
    var showViewerDetails by remember { mutableStateOf(false) }
    // 第 2 项：多图下载菜单。用 COUI 原生菜单 + 触摸锚点，锚定手指按下的位置展开。
    var showDownloadMenu by remember { mutableStateOf(false) }
    val downloadMenuAnchor = dev.dimension.flare.ui.component.platform.rememberCouiMenuTouchAnchor()
    LaunchedEffect(playbackSettings.saveFailed) {
        if (playbackSettings.saveFailed) {
            Toast.makeText(context, R.string.media_playback_speed_save_error, Toast.LENGTH_SHORT).show()
            playbackSettings.clearError()
        }
    }
    MediaLandscapeEffect(
        enabled = state.isLandscapeViewing,
        originalOrientation = state.originalOrientation,
        setOriginalOrientation = state::setOriginalOrientation,
    )
    LaunchedEffect(pagerState.currentPage) {
        state.setCurrentPage(pagerState.currentPage)
        isFastPlayback = false
    }
    MediaViewerPlaybackTheme {
        val motionScheme = MaterialTheme.motionScheme
        val mediaItems = medias.takeSuccess().orEmpty()
        mediaItems.getOrNull(pagerState.currentPage - 1)?.let { PrefetchAdjacentMediaEffect(it) }
        mediaItems.getOrNull(pagerState.currentPage + 1)?.let { PrefetchAdjacentMediaEffect(it) }
        MediaViewerSelection(mediaItems.map { it.url }, pagerState.currentPage)
        val swiperState =
            rememberSwiperState(
                onDismiss = onDismiss,
            )
        // 图片查看器自建采样源：轮播区对顶栏凝光按钮提供实时取景；查看器恒为深色主题。
        val viewerBackdrop = dev.dimension.flare.ui.component.rememberFlareCouiBackdrop()
        var viewerVideoBlurFrame by remember { mutableStateOf<ImageBitmap?>(null) }
        LaunchedEffect(pagerState.currentPage) { viewerVideoBlurFrame = null }
        // SurfaceView/视频纹理不能录入 GraphicsLayer；给整页套 backdrop 会让视频画面消失。
        // 只在图片页启用取景，视频页让原生视频层直接输出。
        val backdropEnabled =
            mediaItems.getOrNull(pagerState.currentPage) !is UiMedia.Video
        CompositionLocalProvider(
            dev.dimension.flare.ui.component.LocalFlareCouiBackdrop provides viewerBackdrop,
            com.itos.coui.theme.LocalCouiDarkTheme provides true,
        ) {
            com.itos.coui.menu.ProvideCouiMenuBackdrop(backdrop = viewerBackdrop) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 1 - swiperState.progress))
                        .alpha(1 - swiperState.progress)
            ) {
            MediaPostSheet(
                post = currentStatus,
                quotes = currentQuotes,
                // 旧底部帖子抽屉已删除，详情改由下方 COUI sheet 承载。
                visible = false,
                uriHandler = uriHandler,
            ) { postPeekHeight ->
                Row {
                    Box(
                        modifier = Modifier.weight(1f),
                    ) {
                        Swiper(
                            state = swiperState,
                            // 采样源挂载点：仅录制轮播正文，顶栏/底部控件在其外可安全凝光取景。
                            modifier =
                                // 缩放/拖移期间不录背影：实时采样会跟着每帧变形的图层重录，
                                // 采样帧与画面不同步就会出现「图里抖动」。
                                if (backdropEnabled && !state.lockPager) {
                                    Modifier.couiBackdrop(viewerBackdrop)
                                } else {
                                    Modifier
                                },
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                userScrollEnabled = !state.lockPager,
                                // Keep the loading placeholder attached to the image originally tapped.
                                key = { index -> if (medias is UiState.Success) index else initialIndex },
                            ) { index ->
                                val pageImage = mediaItems.getOrNull(index)?.takeIf { it is UiMedia.Image || it is UiMedia.Gif }
                                val displayedImage = pageImage?.let(translation::displayed)
                                var pageLoad by remember(displayedImage) { mutableStateOf<ViewerImageLoad?>(null) }
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    AnimatedContent(
                                        medias,
                                        transitionSpec = {
                                            fadeIn() togetherWith fadeOut()
                                        },
                                    ) { pageState ->
                                        pageState.onSuccess { medias ->
                                            val media = medias.getOrNull(index)
                                            if (media == null) {
                                                CompositionLocalProvider(
                                                    LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                                                ) {
                                                    ListEmptyView(
                                                        modifier = Modifier.fillMaxSize(),
                                                        text = stringResource(R.string.empty_media),
                                                        icon = FontAwesomeIcons.Solid.Images,
                                                    )
                                                }
                                                return@onSuccess
                                            }
                                            if (pagerState.currentPage != index || media is UiMedia.Image || media is UiMedia.Gif) {
                                                ImageItem(
                                                    onOriginalLoad = if (media == pageImage) { load -> pageLoad = load } else null,
                                                    translating = translation.item(media).loading,
                                                    modifier =
                                                        Modifier
                                                            .fillMaxSize(),
                                                    media =
                                                        if (media is UiMedia.Image ||
                                                            media is UiMedia.Gif
                                                        ) {
                                                            translation.displayed(media)
                                                        } else {
                                                            media.preview
                                                        },
                                                    onLoadError = {
                                                        val result = translation.displayed(media)
                                                        if (result.url != media.url) translation.imageFailed(media, result.url)
                                                    },
                                                    description = media.accessibleDescription(),
                                                    onClick = {
                                                        state.setShowUi(!state.showUi)
                                                    },
                                                    setLockPager = {
                                                        if (pagerState.currentPage == index) {
                                                            if (!isBigScreen) {
                                                                state.setShowUi(!it)
                                                            }
                                                            state.setLockPager(it)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        hapticFeedback.performHapticFeedback(
                                                            HapticFeedbackType.LongPress,
                                                        )
                                                        if (currentStatus != null) showViewerDetails = true
                                                    },
                                                )
                                            } else if (media is UiMedia.Ugoira) {
                                                val zoom = rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = 10f))
                                                LaunchedEffect(zoom) {
                                                    snapshotFlow { (zoom.zoomFraction ?: 0f) > .01f }
                                                        .distinctUntilChanged()
                                                        .collectLatest { locked ->
                                                            if (!locked) delay(160)
                                                            state.setLockPager(locked)
                                                        }
                                                }
                                                UgoiraPlayer(media, Modifier.fillMaxSize().zoomable(zoom))
                                            } else if (media is UiMedia.Video && media.kind == UiMedia.Video.Kind.LivePhoto) {
                                                LivePhotoViewer(
                                                    media = media,
                                                    onUiToggle = { state.setShowUi(!state.showUi) },
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else if (media is UiMedia.Video) {
                                                val selectedSpeed = playbackSettings.speedFor(media)
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .fillMaxSize(),
                                                ) {
                                                    val videoPreview = media.preview
                                                    if (videoPreview != null) {
                                                        NetworkImage(
                                                            model = videoPreview,
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    // 上下黑边用同一帧的模糊版本填充，不再露出清晰视频。
                                                                    .blur(28.dp),
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    .background(Color.Black),
                                                        )
                                                    }
                                                    // BiliPai 同款思路：SurfaceView 用 PixelCopy 低分辨率采样，
                                                    // 只把采样帧作为模糊背板，不包住视频层。
                                                    viewerVideoBlurFrame?.let { frame ->
                                                        Box(
                                                            modifier =
                                                                Modifier
                                                                    .fillMaxSize()
                                                                    .couiBackdrop(viewerBackdrop),
                                                        ) {
                                                            Image(
                                                                bitmap = frame,
                                                                contentDescription = null,
                                                                contentScale = ContentScale.Crop,
                                                                modifier =
                                                                    Modifier
                                                                        .fillMaxSize()
                                                                        .blur(26.dp)
                                                                        .alpha(0.92f),
                                                            )
                                                        }
                                                    }
                                                    VideoPlayer(
                                                        media = media,
                                                        contentDescription = media.accessibleDescription(),
                                                        modifier = Modifier.fillMaxSize(),
                                                        aspectRatio = media.aspectRatio,
                                                        autoPlay = selectedSpeed != null,
                                                        playbackSpeed =
                                                            if (isFastPlayback) {
                                                                FAST_PLAYBACK_SPEED
                                                            } else {
                                                                selectedSpeed?.rate
                                                                    ?: NORMAL_PLAYBACK_SPEED
                                                            },
                                                        onClick = null,
                                                        showControls = true,
                                                        keepScreenOn = true,
                                                        muted = false,
                                                        contentScale = ContentScale.Fit,
                                                        backgroundAudio = LocalGlobalAppearance.current.videoBackgroundAudio,
                                                        fullscreenLoadingIndicator = true,
                                                        onVideoFrame = { viewerVideoBlurFrame = it },
                                                    )
                                                    surfaceBindingManager.playerFor(media)?.let { player ->
                                                        key(media.url) {
                                                            VideoGestureOverlay(
                                                                player = player,
                                                                onClick = {
                                                                    state.setShowUi(!state.showUi)
                                                                },
                                                                onFastPlaybackChanged = {
                                                                    isFastPlayback = it
                                                                },
                                                                modifier = Modifier.fillMaxSize(),
                                                            )
                                                        }
                                                    }
                                                }
                                            } else if (media is UiMedia.Audio) {
                                                VideoPlayer(
                                                    media = media,
                                                    contentDescription = media.accessibleDescription(),
                                                    autoPlay = false,
                                                    onClick = {
                                                        state.setShowUi(!state.showUi)
                                                    },
                                                    fullscreenLoadingIndicator = true,
                                                    onLongClick = {
                                                        hapticFeedback.performHapticFeedback(
                                                            HapticFeedbackType.LongPress,
                                                        )
                                                        if (currentStatus != null) showViewerDetails = true
                                                    },
                                                )
                                            }
                                        }
                                        if (pageState !is UiState.Success) {
                                            if (preview != null) {
                                                ImageItem(
                                                    media = preview.toUiImage(proxy = previewProxy),
                                                    description = null,
                                                    onClick = { /*TODO*/ },
                                                    setLockPager = {
                                                        if (!isBigScreen) {
                                                            state.setShowUi(!it)
                                                        }
                                                        state.setLockPager(it)
                                                    },
                                                    modifier =
                                                        Modifier
                                                            .fillMaxSize(),
                                                    onLongClick = { },
                                                )
                                            } else {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .aspectRatio(1f)
                                                            .fillMaxSize()
                                                            .placeholder(pageState is UiState.Loading),
                                                )
                                            }
                                        }
                                    }
                                    val loadingOriginal =
                                        pageImage != null && displayedImage?.isRemote == true && !translation.item(pageImage).loading
                                    ImageLoadingIndicator(
                                        pending = medias is UiState.Loading || (loadingOriginal && pageLoad?.finished != true),
                                        progress = { pageLoad?.fraction },
                                        // 第 5 项：图片查看器在整页 Box 的内容垂直居中区域，
                                        // 必须显式对齐到顶部；状态栏下方再让出顶栏高度。
                                        modifier =
                                            Modifier
                                                .align(Alignment.TopCenter)
                                                .systemBarsPadding()
                                                .padding(top = 56.dp),
                                    )
                                }
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.showUi,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter),
                            enter =
                                slideInVertically(
                                    motionScheme.defaultSpatialSpec(),
                                ) { -it } + fadeIn(motionScheme.defaultEffectsSpec()),
                            exit =
                                slideOutVertically(motionScheme.defaultSpatialSpec()) { -it } + fadeOut(motionScheme.defaultEffectsSpec()),
                        ) {
                            Row(
                                modifier =
                                    Modifier
                                        .systemBarsPadding()
                                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // COUI 凝光按钮：对轮播正文实时取景 + 半径 80 背景模糊。
                                CouiGlowIconButton(
                                    monochrome = true,
                                    onClick = {
                                        onDismiss.invoke()
                                    },
                                    imageVector = FontAwesomeIcons.Solid.Xmark,
                                    contentDescription = stringResource(id = R.string.navigate_back),
                                )
                            }
                        }

                        val currentMedia = medias.takeSuccess()?.getOrNull(state.currentPage)
                        val isCurrentVideo = currentMedia is UiMedia.Video
                        val shouldShowBottomUi =
                            when {
                                state.isLandscapeViewing -> {
                                    isCurrentVideo &&
                                        (state.showUi || isFastPlayback)
                                }

                                isCurrentVideo -> {
                                    state.showUi || isFastPlayback
                                }

                                else -> {
                                    state.showUi &&
                                        (pagerState.pageCount > 1)
                                }
                            }
                        val viewerCurrent = medias.takeSuccess()?.getOrNull(state.currentPage)
                        val viewerIsVideo = viewerCurrent is UiMedia.Video
                        val viewerIsImage = viewerCurrent is UiMedia.Image || viewerCurrent is UiMedia.Gif
                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.showUi,
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .widthIn(max = 460.dp),
                            enter = slideInVertically(motionScheme.defaultSpatialSpec()) { it } + fadeIn(motionScheme.defaultEffectsSpec()),
                            exit = slideOutVertically(motionScheme.defaultSpatialSpec()) { it } + fadeOut(motionScheme.defaultEffectsSpec()),
                        ) {
                            androidx.compose.foundation.layout.Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val viewerVideo = viewerCurrent as? UiMedia.Video
                                if (viewerVideo != null) {
                                    val viewerSpeed = playbackSettings.speedFor(viewerVideo)
                                    if (viewerSpeed != null) {
                                        surfaceBindingManager.playerFor(viewerVideo)?.let { player ->
                                            key(viewerVideo.url) {
                                                PlayerControl(
                                                    player = player,
                                                    selectedSpeed = viewerSpeed,
                                                    videoFrame = viewerVideoBlurFrame,
                                                    onSpeedSelected =
                                                        if (viewerVideo.kind == UiMedia.Video.Kind.Video) {
                                                            playbackSettings::selectSpeed
                                                        } else {
                                                            null
                                                        },
                                                    isFastPlayback = isFastPlayback,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                    }
                                }
                                // 第 2 项：多图帖子在悬浮操作栏上方显示圆点浮标，当前图圆点稍大。
                                val viewerMediaCount = medias.takeSuccess()?.size ?: 0
                                if (viewerIsImage && viewerMediaCount > 1) {
                                    ViewerMediaDotIndicator(
                                        total = viewerMediaCount,
                                        current = state.currentPage,
                                    )
                                }
                                Box(
                                    modifier =
                                        androidx.compose.ui.Modifier
                                            .fillMaxWidth()
                                            .couiMenuTouchAnchor(downloadMenuAnchor),
                                ) {
                                ViewerFloatingActionBar(
                                    isVideo = viewerIsVideo,
                                    isImage = viewerIsImage,
                                    hasPost = currentStatus != null,
                                    onShareCard = { currentStatus?.let { onShareCard?.invoke(it) } },
                                    onShareImage = {
                                        (viewerCurrent as? UiMedia.Image)?.let(shareMedia)
                                    },
                                    onFullscreen = {
                                        state.setLandscapeViewing(!state.isLandscapeViewing)
                                    },
                                    onDownload = {
                                        val mediaCount = currentPostMedias.size
                                        if (mediaCount > 1) {
                                            // 多图帖子：先弹菜单让用户选「当前 / 全部」。
                                            // 走 anchor.open，COUI 会把菜单锚定到这次按下的触点。
                                            downloadMenuAnchor.open { showDownloadMenu = true }
                                        } else {
                                            viewerCurrent?.let { media ->
                                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                                    if (!permissionState.status.isGranted) {
                                                        permissionState.launchPermissionRequest()
                                                    } else {
                                                        saveMedia(media)
                                                    }
                                                } else {
                                                    saveMedia(media)
                                                }
                                            }
                                        }
                                    },
                                    onDetails = { showViewerDetails = true },
                                )
                                }
                            }
                        }
                }
            }
            // 多图下载菜单：COUI 原生菜单，材质为凝光模糊玻璃，位置锚定手指按下的触点。
            dev.dimension.flare.ui.component.CouiDropdownMenu(
                expanded = showDownloadMenu,
                onDismissRequest = { showDownloadMenu = false },
                items =
                    listOf(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = ViewerDownloadTarget.Current,
                            label = stringResource(R.string.viewer_download_current),
                            icon = FontAwesomeIcons.Solid.Download,
                        ),
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = ViewerDownloadTarget.All,
                            label = stringResource(R.string.viewer_download_all),
                            icon = FontAwesomeIcons.Solid.Download,
                        ),
                    ),
                onItemClick = { target ->
                    showDownloadMenu = false
                    when (target) {
                        ViewerDownloadTarget.Current ->
                            medias.takeSuccess()?.getOrNull(state.currentPage)?.let { media ->
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !permissionState.status.isGranted) {
                                    permissionState.launchPermissionRequest()
                                } else {
                                    saveMedia(media)
                                }
                            }
                        ViewerDownloadTarget.All ->
                            currentPostMedias.takeIf { it.isNotEmpty() }?.let { list ->
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && !permissionState.status.isGranted) {
                                    permissionState.launchPermissionRequest()
                                } else {
                                    saveAllMedia(list)
                                }
                            }
                    }
                },
                anchor = downloadMenuAnchor,
            )
        }
        val translationCurrent = medias.takeSuccess()?.getOrNull(state.currentPage)
        translationCurrent?.let { current ->
            ImageTranslationErrorDialog(translation, current)
        }
        val detailsPost = currentStatus
        if (showViewerDetails && detailsPost != null) {
            // 面板内点帖子会走 deeplink 直接跳详情页；先让面板完整收起再跳，
            // 避免「面板退场 + 页面切换」两层动画叠在一起。
            var pendingDetailUri by remember { mutableStateOf<String?>(null) }
            var collapsingDetails by remember { mutableStateOf(false) }
            LaunchedEffect(pendingDetailUri) {
                if (pendingDetailUri != null) collapsingDetails = true
            }
            val detailsUriHandler =
                remember(uriHandler) {
                    object : UriHandler {
                        override fun openUri(uri: String) {
                            if (uri.startsWith("http://") ||
                                uri.startsWith("https://") ||
                                uri.startsWith("flare-event://")
                            ) {
                                // 翻译等事件直接交给全局 deep link 处理器，面板保持打开即可刷新译文。
                                uriHandler.openUri(uri)
                            } else {
                                pendingDetailUri = uri
                            }
                        }
                    }
                }
            ModalBottomSheet(
                onDismissRequest = {
                    showViewerDetails = false
                    collapsingDetails = false
                    pendingDetailUri?.let { uriHandler.openUri(it) }
                    pendingDetailUri = null
                },
                adaptiveContentHeight = true,
                // 详情面板内容是一整段长帖，没有内部滚动容器，交给面板自身滚动。
                scrollableContent = true,
                containerColor = Color.Transparent,
                dismissSignal = collapsingDetails,
            ) {
                androidx.compose.foundation.layout.Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    CompositionLocalProvider(
                        LocalUriHandler provides detailsUriHandler,
                        LocalStatusBackgroundColor provides Color.Transparent,
                    ) {
                        CommonStatusComponent(
                            item = detailsPost,
                            quotes = currentQuotes,
                            showMedia = false,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = Int.MAX_VALUE,
                            showExpandButton = false,
                            isQuote = false,
                            isDetail = false,
                            forceHideActions = false,
                        )
                    }
                    // 第 1 项：详情面板补上帖子发布日期（完整时间，与详情页口径一致）。
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, start = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.status_published_label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        dev.dimension.flare.ui.component.DateTimeText(
                            data = detailsPost.createdAt,
                            fullTime = true,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        )
                    }
                }
            }
        }
        if (state.showSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    state.setShowSheet(false)
                },
            ) {
                ListItem(
                    modifier =
                        Modifier
                            .clickable {
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                    if (!permissionState.status.isGranted) {
                                        permissionState.launchPermissionRequest()
                                    } else {
                                        medias.onSuccess { medias ->
                                            medias.getOrNull(state.currentPage)?.let(saveMedia)
                                        }
                                    }
                                } else {
                                    medias.onSuccess { medias ->
                                        medias.getOrNull(state.currentPage)?.let(saveMedia)
                                    }
                                }
                                state.setShowSheet(false)
                            },
                    colors =
                        ListItemDefaults.colors(
                            containerColor = Color.Transparent,
                        ),
                    elevation = ListItemDefaults.elevation(),
                    content = {
                        Text(stringResource(id = R.string.media_menu_save))
                    },
                )
                medias.onSuccess { medias ->
                    if (medias.size > 1) {
                        ListItem(
                            modifier =
                                Modifier
                                    .clickable {
                                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                                            if (!permissionState.status.isGranted) {
                                                permissionState.launchPermissionRequest()
                                            } else {
                                                saveAllMedia(medias)
                                            }
                                        } else {
                                            saveAllMedia(medias)
                                        }
                                        state.setShowSheet(false)
                                    },
                            colors =
                                ListItemDefaults.colors(
                                    containerColor = Color.Transparent,
                                ),
                            elevation = ListItemDefaults.elevation(),
                            content = {
                                Text(stringResource(id = R.string.media_menu_download_all))
                            },
                        )
                    }

                    val current = medias.getOrNull(state.currentPage)
                    if (current is UiMedia.Image) {
                        if (translation.canRegenerate(current)) {
                            ListItem(
                                modifier =
                                    Modifier.clickable {
                                        translation.regenerate(current)
                                        state.setShowSheet(false)
                                    },
                                content = { Text(imageTranslationText("Translate again")) },
                            )
                        }
                        ListItem(
                            modifier =
                                Modifier
                                    .clickable {
                                        shareMedia(current)
                                        state.setShowSheet(false)
                                    },
                            colors =
                                ListItemDefaults.colors(
                                    containerColor = Color.Transparent,
                                ),
                            elevation = ListItemDefaults.elevation(),
                            content = {
                                Text(stringResource(id = R.string.media_menu_share_image))
                            },
                        )
                    }
                }

                medias.onSuccess { medias ->
                    val label = stringResource(R.string.media_menu_media_link)
                    val current = medias.getOrNull(state.currentPage) ?: return@onSuccess
                    ListItem(
                        modifier =
                            Modifier
                                .clickable {
                                    scope.launch {
                                        val url = current.url
                                        clipboard.setClipEntry(
                                            ClipEntry(
                                                ClipData.newPlainText(
                                                    label,
                                                    url,
                                                ),
                                            ),
                                        )
                                        state.setShowSheet(false)
                                    }
                                },
                        colors =
                            ListItemDefaults.colors(
                                containerColor = Color.Transparent,
                            ),
                        elevation = ListItemDefaults.elevation(),
                        content = {
                            Text(stringResource(id = R.string.media_menu_copy_link))
                        },
                    )
                }
            }
        }
        }
    }
            }
}
}

@Composable
private fun MediaViewerPlaybackTheme(content: @Composable () -> Unit) {
    MediaViewerPlayback {
        FlareTheme(darkTheme = true, content = content)
    }
}

@Composable
private fun MediaPageSlider(
    pageCount: Int,
    currentPage: Int,
    onPageSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxPage = (pageCount - 1).coerceAtLeast(0)
    var isDragging by remember { mutableStateOf(false) }
    val sliderState =
        remember(pageCount) {
            SliderState(
                value = currentPage.coerceIn(0, maxPage).toFloat(),
                steps = (pageCount - 2).coerceAtLeast(0),
                trackRange = 0f..maxPage.toFloat(),
            )
        }
    LaunchedEffect(currentPage, maxPage, isDragging) {
        if (!isDragging) {
            sliderState.value = currentPage.coerceIn(0, maxPage).toFloat()
        }
    }

    val sliderPage = sliderState.value.roundToInt().coerceIn(0, maxPage)
    val positionLabel = stringResource(R.string.media_page_position)
    val pageDescription = stringResource(R.string.media_page_of, sliderPage + 1, pageCount)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = (sliderPage + 1).toString(),
            style = MaterialTheme.typography.labelMedium,
        )
        Slider(
            value = sliderState.value,
            valueRange = 0f..maxPage.toFloat(),
            steps = (pageCount - 2).coerceAtLeast(0),
            onValueChange = { value ->
                val page = value.roundToInt().coerceIn(0, maxPage)
                isDragging = true
                sliderState.value = page.toFloat()
                if (page != currentPage) {
                    onPageSelected(page)
                }
            },
            onValueChangeFinished = {
                val page = sliderState.value.roundToInt().coerceIn(0, maxPage)
                isDragging = false
                if (page != currentPage) {
                    onPageSelected(page)
                }
            },
            modifier =
                Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = positionLabel
                        stateDescription = pageDescription
                    },
        )
        Text(
            text = pageCount.toString(),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private const val SEEK_SETTLE_TOLERANCE_MS = 250L
private const val SEEK_END_LOOP_POSITION_MS = 500L
private const val SEEK_SETTLE_TIMEOUT_MS = 350L
private val SPEED_SLOT_MIN_WIDTH = 64.dp
private val PLAYER_CONTROL_MIN_HEIGHT = 48.dp
internal const val PLAYER_CONTROL_TEST_TAG = "video-player-control"
internal val PLAYER_CONTROL_MIN_SINGLE_ROW_WIDTH = 460.dp
internal val PLAYER_CONTROL_MIN_SINGLE_ROW_SLIDER_WIDTH = 180.dp

internal fun shouldUseSingleRowPlayerControl(
    availableWidthDp: Float,
    reservedNonSliderWidthDp: Float,
): Boolean =
    availableWidthDp >= PLAYER_CONTROL_MIN_SINGLE_ROW_WIDTH.value &&
        availableWidthDp - reservedNonSliderWidthDp >= PLAYER_CONTROL_MIN_SINGLE_ROW_SLIDER_WIDTH.value

internal data class PlayerControlLayoutMetrics(
    val useSingleRow: Boolean,
    val sliderWidthPx: Int,
)

internal fun resolvePlayerControlLayout(
    maxWidthPx: Int,
    playWidthPx: Int,
    timeWidthPx: Int,
    reservedSpeedWidthPx: Int,
    singleRowSpacingPx: Int,
    minSingleRowWidthPx: Int,
    minSingleRowSliderWidthPx: Int,
): PlayerControlLayoutMetrics {
    val safeMaxWidthPx = maxWidthPx.coerceAtLeast(0)
    val reservedNonSliderWidthPx = playWidthPx + timeWidthPx + reservedSpeedWidthPx + singleRowSpacingPx * 3
    val useSingleRow =
        safeMaxWidthPx >= minSingleRowWidthPx &&
            safeMaxWidthPx - reservedNonSliderWidthPx >= minSingleRowSliderWidthPx
    val sliderWidthPx =
        if (useSingleRow) {
            (safeMaxWidthPx - reservedNonSliderWidthPx).coerceAtLeast(0)
        } else {
            safeMaxWidthPx
        }
    return PlayerControlLayoutMetrics(
        useSingleRow = useSingleRow,
        sliderWidthPx = sliderWidthPx,
    )
}

internal data class PendingVideoSeek(
    val targetPositionMs: Long,
    val previousPositionMs: Long,
    val startedAtMs: Long,
    val isPlaying: Boolean,
)

internal fun hasPendingVideoSeekSettled(
    playerPositionMs: Long,
    pendingSeek: PendingVideoSeek,
    durationMs: Long,
    nowMs: Long,
): Boolean {
    if (nowMs - pendingSeek.startedAtMs >= SEEK_SETTLE_TIMEOUT_MS) return true
    if (abs(playerPositionMs - pendingSeek.targetPositionMs) <= SEEK_SETTLE_TOLERANCE_MS) return true
    if (
        pendingSeek.isPlaying &&
        durationMs > SEEK_END_LOOP_POSITION_MS &&
        pendingSeek.previousPositionMs > SEEK_END_LOOP_POSITION_MS &&
        pendingSeek.targetPositionMs >= durationMs - SEEK_SETTLE_TOLERANCE_MS &&
        playerPositionMs <= SEEK_END_LOOP_POSITION_MS
    ) {
        return true
    }
    return false
}

private fun formatPlayerTime(
    positionMs: Long,
    durationMs: Long,
): Pair<String, String> {
    val formattedDuration = durationMs.milliseconds.humanize()
    val formattedTime =
        buildString {
            append(positionMs.milliseconds.humanize())
            append(" / ")
            append(formattedDuration)
        }
    return formattedTime to formattedDuration
}

@androidx.annotation.OptIn(UnstableApi::class)
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerControl(
    player: ExoPlayer,
    selectedSpeed: VideoPlaybackSpeed,
    onSpeedSelected: ((VideoPlaybackSpeed) -> Unit)?,
    modifier: Modifier = Modifier,
    isFastPlayback: Boolean = false,
    videoFrame: ImageBitmap? = null,
) {
    val playPauseButtonState = rememberPlayPauseButtonState(player)
    val playbackPositionLabel = stringResource(R.string.media_playback_position)
    var isLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(player) {
        while (!isLoaded) {
            isLoaded = player.playbackState == androidx.media3.common.Player.STATE_READY
            awaitFrame()
        }
    }
    var time by remember { mutableStateOf("") }
    var isSliderChanging by remember { mutableStateOf(false) }
    val sliderState = rememberSliderState()
    var showSpeedMenu by remember { mutableStateOf(false) }
    if (!isSliderChanging) {
        LaunchedEffect(player, playPauseButtonState.showPlay) {
            while (true) {
                val duration = player.duration.coerceAtLeast(0)
                val position = player.currentPosition.coerceIn(0, duration)
                sliderState.value = if (duration > 0) position.toFloat() / duration else 0f
                time =
                    buildString {
                        append(position.milliseconds.humanize())
                        append(" / ")
                        append(duration.milliseconds.humanize())
                    }
                if (playPauseButtonState.showPlay) break
                awaitFrame()
            }
        }
    }

    fun seekBy(deltaMillis: Long) {
        val duration = player.duration.coerceAtLeast(0)
        if (duration <= 0) return
        player.seekTo((player.currentPosition + deltaMillis).coerceIn(0, duration))
        isSliderChanging = false
    }

    val speedMenuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    Box(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = isFastPlayback,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Row(
                    modifier =
                        Modifier
                            .padding(top = 8.dp)
                            .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FAIcon(
                        FontAwesomeIcons.Solid.GaugeHigh,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color.White,
                    )
                    Text(
                        VideoPlaybackSpeed.DOUBLE.label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            // 全部播控都在同一枚玻璃胶囊内部：快退 → 播放/暂停 → 快进 → 进度条 → 倍速。
            VideoProgressPill(
                player = player,
                isLoaded = isLoaded,
                videoFrame = videoFrame,
                contentDescription = playbackPositionLabel,
                showPlay = playPauseButtonState.showPlay,
                playEnabled = playPauseButtonState.isEnabled,
                onPlayPause = playPauseButtonState::onClick,
                onSeekBackward = { seekBy(-10_000L) },
                onSeekForward = { seekBy(10_000L) },
                speedLabel = selectedSpeed.label,
                showSpeed = onSpeedSelected != null,
                onSpeedClick = { speedMenuAnchor.open { showSpeedMenu = true } },
                speedMenuAnchor = speedMenuAnchor,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (onSpeedSelected != null) {
            dev.dimension.flare.ui.component.CouiChoiceMenu(
                expanded = showSpeedMenu,
                onDismissRequest = { showSpeedMenu = false },
                items = VideoPlaybackSpeed.entries.map { it to it.label },
                selectedKey = selectedSpeed,
                anchor = speedMenuAnchor,
                offset = androidx.compose.ui.unit.DpOffset(x = 0.dp, y = (-12).dp),
                onSelect = { speed ->
                    onSpeedSelected(speed)
                    showSpeedMenu = false
                },
            )
        }
    }
}

/** 截取视频帧底部区域，供位于画面底部的播控胶囊取景。 */
private fun ImageBitmap.cropBottomRegion(ratio: Float): ImageBitmap {
    val source = this.asAndroidBitmap()
    val cropHeight = (source.height * ratio).toInt().coerceIn(1, source.height)
    return android.graphics.Bitmap
        .createBitmap(source, 0, source.height - cropHeight, source.width, cropHeight)
        .asImageBitmap()
}

/**
 * 视频播控胶囊：快退、播放/暂停、快进、进度条、倍速全部收在同一枚
 * COUI 玻璃胶囊内部，进度条不再单独占一个外置胶囊。
 */
@androidx.annotation.OptIn(UnstableApi::class)
// COUI 17.0.1 把 ConicGlowProgressBar 迁到 ProgressBar，这里按旧签名继续用，行为不变。
@Suppress("DEPRECATION")
@Composable
private fun VideoProgressPill(
    player: ExoPlayer,
    isLoaded: Boolean,
    contentDescription: String,
    showPlay: Boolean,
    playEnabled: Boolean,
    onPlayPause: () -> Unit,
    onSeekBackward: () -> Unit,
    onSeekForward: () -> Unit,
    speedLabel: String,
    showSpeed: Boolean,
    onSpeedClick: () -> Unit,
    speedMenuAnchor: com.itos.coui.menu.CouiMenuAnchor? = null,
    videoFrame: ImageBitmap? = null,
    modifier: Modifier = Modifier,
) {
    var fraction by remember { mutableFloatStateOf(0f) }
    val windowBackdrop = com.itos.coui.menu.rememberCouiWindowBackdrop()
    val fallbackBackdrop = com.itos.coui.backdrop.rememberCouiBackdrop()
    val backdrop = windowBackdrop ?: fallbackBackdrop

    LaunchedEffect(player) {
        while (true) {
            val duration = player.duration.coerceAtLeast(0)
            val position = player.currentPosition.coerceIn(0, duration)
            fraction = if (duration > 0) position.toFloat() / duration else 0f
            awaitFrame()
        }
    }

    val accentColor = MaterialTheme.colorScheme.primary
    val couiEnabled =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            dev.dimension.flare.ui.component.CouiRuntime.enabled
    val shapeModifier =
        if (couiEnabled) {
            Modifier.drawCouiBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                effects = {
                    blur(radius = 18.dp.toPx())
                },
                onDrawSurface = {
                    drawRect(Color.Black.copy(alpha = 0.22f))
                },
            )
        } else {
            Modifier.background(Color.Black.copy(alpha = 0.46f), CircleShape)
        }

    Box(
        modifier =
            modifier
                .height(46.dp)
                .clip(CircleShape)
                .then(shapeModifier)
                .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        // 进度胶囊位于视频底部，只取整帧的底部区域做材质，避免模糊采样到画面中上部。
        val bottomFrame =
            androidx.compose.runtime.remember(videoFrame) {
                videoFrame?.cropBottomRegion(0.4f)
            }
        bottomFrame?.let { frame ->
            Image(
                bitmap = frame,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .matchParentSize()
                        .blur(18.dp)
                        .alpha(0.82f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CompactPlayerIcon(
                onClick = onSeekBackward,
                imageVector = FontAwesomeIcons.Solid.Backward,
                contentDescription = stringResource(R.string.media_seek_backward),
                enabled = isLoaded,
            )
            CompactPlayerIcon(
                onClick = onPlayPause,
                imageVector = if (showPlay) FontAwesomeIcons.Solid.Play else FontAwesomeIcons.Solid.Pause,
                contentDescription = stringResource(if (showPlay) R.string.media_play else R.string.media_pause),
                enabled = isLoaded && playEnabled,
            )
            CompactPlayerIcon(
                onClick = onSeekForward,
                imageVector = FontAwesomeIcons.Solid.Forward,
                contentDescription = stringResource(R.string.media_seek_forward),
                enabled = isLoaded,
            )
            if (couiEnabled) {
                com.itos.coui.progressbar.ConicGlowProgressBar(
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { this.contentDescription = contentDescription },
                    progress = fraction,
                    playing = player.isPlaying,
                    enabled = isLoaded,
                    color = accentColor,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    elapsedText = { value ->
                        val duration = player.duration.coerceAtLeast(0)
                        (duration * value).toLong().milliseconds.humanize()
                    },
                    durationText = player.duration.coerceAtLeast(0).milliseconds.humanize(),
                    onSeek = { value ->
                        val duration = player.duration.coerceAtLeast(0)
                        if (duration > 0) {
                            val coerced = value.coerceIn(0f, 1f)
                            fraction = coerced
                            player.seekTo((duration * coerced).toLong())
                        }
                    },
                )
            } else {
                Slider(
                    value = fraction,
                    onValueChange = { value ->
                        fraction = value
                        val duration = player.duration.coerceAtLeast(0)
                        if (duration > 0) player.seekTo((duration * value).toLong())
                    },
                    enabled = isLoaded,
                    modifier =
                        Modifier
                            .weight(1f)
                            .semantics { this.contentDescription = contentDescription },
                )
            }
            if (showSpeed) {
                CompactPlayerIcon(
                    onClick = onSpeedClick,
                    imageVector = FontAwesomeIcons.Solid.GaugeHigh,
                    contentDescription = speedLabel,
                    enabled = isLoaded,
                    menuAnchor = speedMenuAnchor,
                )
            }
        }
    }
}

@Composable
private fun CompactPlayerIcon(
    onClick: () -> Unit,
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    menuAnchor: com.itos.coui.menu.CouiMenuAnchor? = null,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier
                .size(32.dp)
                .then(
                    if (menuAnchor != null) {
                        Modifier.couiMenuAnchor(menuAnchor)
                    } else {
                        Modifier
                    },
                ),
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = Modifier.size(16.dp),
            tint = Color.White.copy(alpha = if (enabled) 0.94f else 0.38f),
        )
    }
}

/**
 * 图片/视频查看器底部 COUI 悬浮操作栏：
 * 分享卡片、分享图片、全屏、下载、详情。图片/视频按当前内容动态启用。
 */
@Composable
private fun ViewerFloatingActionBar(
    isVideo: Boolean,
    isImage: Boolean,
    hasPost: Boolean,
    onShareCard: () -> Unit,
    onShareImage: () -> Unit,
    onFullscreen: () -> Unit,
    onDownload: () -> Unit,
    onDetails: () -> Unit,
) {
    val localBackdrop = dev.dimension.flare.ui.component.LocalFlareCouiBackdrop.current
    if (android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && localBackdrop != null) {
        val items =
            buildList {
                add(
                    com.itos.coui.floatingtoolbar.CouiFloatingToolbarItem(
                        value = ViewerAction.ShareCard,
                        label = stringResource(R.string.viewer_action_share_card),
                        icon = FontAwesomeIcons.Solid.ShareNodes,
                        enabled = hasPost,
                    ),
                )
                if (isImage) {
                    add(
                        com.itos.coui.floatingtoolbar.CouiFloatingToolbarItem(
                            value = ViewerAction.ShareImage,
                            label = stringResource(R.string.viewer_action_share_image),
                            icon = FontAwesomeIcons.Solid.Image,
                            enabled = true,
                        ),
                    )
                }
                if (isVideo) {
                    add(
                        com.itos.coui.floatingtoolbar.CouiFloatingToolbarItem(
                            value = ViewerAction.Fullscreen,
                            label = stringResource(R.string.viewer_action_fullscreen),
                            icon = FontAwesomeIcons.Solid.Expand,
                            enabled = true,
                        ),
                    )
                }
                add(
                    com.itos.coui.floatingtoolbar.CouiFloatingToolbarItem(
                        value = ViewerAction.Download,
                        label = stringResource(R.string.media_menu_save),
                        icon = FontAwesomeIcons.Solid.Download,
                        enabled = true,
                    ),
                )
                add(
                    com.itos.coui.floatingtoolbar.CouiFloatingToolbarItem(
                        value = ViewerAction.Details,
                        label = stringResource(R.string.viewer_action_details),
                        icon = FontAwesomeIcons.Solid.CircleInfo,
                        enabled = hasPost,
                    ),
                )
            }
        com.itos.coui.floatingtoolbar.FloatingToolbar(
            modifier = Modifier.fillMaxWidth(),
            items = items,
            onItemClick = { action ->
                when (action) {
                    ViewerAction.ShareCard -> onShareCard()
                    ViewerAction.ShareImage -> onShareImage()
                    ViewerAction.Fullscreen -> onFullscreen()
                    ViewerAction.Download -> onDownload()
                    ViewerAction.Details -> onDetails()
                }
            },
            visible = true,
            backdrop = localBackdrop,
            dark = true,
        )
    } else {
        // API < 34 无 COUI 悬浮栏：保留同序号的胶囊按钮，功能不降级。
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CouiGlowIconButton(
                monochrome = true,
                enabled = hasPost,
                onClick = onShareCard,
                imageVector = FontAwesomeIcons.Solid.ShareNodes,
                contentDescription = stringResource(R.string.viewer_action_share_card),
            )
            if (isImage) {
                CouiGlowIconButton(
                    monochrome = true,
                    onClick = onShareImage,
                    imageVector = FontAwesomeIcons.Solid.Image,
                    contentDescription = stringResource(R.string.viewer_action_share_image),
                )
            }
            if (isVideo) {
                CouiGlowIconButton(
                    monochrome = true,
                    onClick = onFullscreen,
                    imageVector = FontAwesomeIcons.Solid.Expand,
                    contentDescription = stringResource(R.string.viewer_action_fullscreen),
                )
            }
            CouiGlowIconButton(
                monochrome = true,
                onClick = onDownload,
                imageVector = FontAwesomeIcons.Solid.Download,
                contentDescription = stringResource(R.string.media_menu_save),
            )
            CouiGlowIconButton(
                monochrome = true,
                enabled = hasPost,
                onClick = onDetails,
                imageVector = FontAwesomeIcons.Solid.CircleInfo,
                contentDescription = stringResource(R.string.viewer_action_details),
            )
        }
    }
}

private enum class ViewerAction {
    ShareCard,
    ShareImage,
    Fullscreen,
    Download,
    Details,
}

@Composable
private fun PlayerSpeedSlotReserveProbe(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .alpha(0f)
                .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        FastPlaybackBadge(
            label = VideoPlaybackSpeed.DOUBLE.label,
            minWidth = SPEED_SLOT_MIN_WIDTH,
        )
        Box(
            modifier =
                Modifier
                    .defaultMinSize(minWidth = SPEED_SLOT_MIN_WIDTH, minHeight = PLAYER_CONTROL_MIN_HEIGHT)
                    .padding(ButtonDefaults.TextButtonContentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = VideoPlaybackSpeed.THREE_QUARTERS.label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AnimatedFastPlaybackBadge(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = visible,
        enter =
            fadeIn(motionScheme.fastEffectsSpec()) +
                expandHorizontally(motionScheme.fastSpatialSpec(), expandFrom = Alignment.End) +
                scaleIn(initialScale = 0.88f, animationSpec = motionScheme.fastSpatialSpec()),
        exit =
            fadeOut(motionScheme.fastEffectsSpec()) +
                shrinkHorizontally(motionScheme.fastSpatialSpec(), shrinkTowards = Alignment.End) +
                scaleOut(targetScale = 0.88f, animationSpec = motionScheme.fastSpatialSpec()),
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerSpeedSlot(
    isFastPlayback: Boolean,
    selectedSpeed: VideoPlaybackSpeed,
    onSpeedSelected: ((VideoPlaybackSpeed) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val density = LocalDensity.current
    var measuredMenuWidthPx by remember { mutableIntStateOf(0) }
    var measuredMenuHeightPx by remember { mutableIntStateOf(0) }
    var measuredBadgeWidthPx by remember { mutableIntStateOf(0) }
    var measuredBadgeHeightPx by remember { mutableIntStateOf(0) }
    val matchedWidth =
        maxOf(
            SPEED_SLOT_MIN_WIDTH,
            with(density) { maxOf(measuredMenuWidthPx, measuredBadgeWidthPx).toDp() },
        )
    val matchedHeight =
        maxOf(
            PLAYER_CONTROL_MIN_HEIGHT,
            with(density) { maxOf(measuredMenuHeightPx, measuredBadgeHeightPx).toDp() },
        )

    if (onSpeedSelected != null) {
        Box(
            modifier = modifier.defaultMinSize(minHeight = matchedHeight),
            contentAlignment = Alignment.Center,
        ) {
            FastPlaybackBadge(
                label = VideoPlaybackSpeed.DOUBLE.label,
                minWidth = SPEED_SLOT_MIN_WIDTH,
                modifier =
                    Modifier
                        .alpha(0f)
                        .clearAndSetSemantics {}
                        .onSizeChanged { size ->
                            if (size.width > 0 && size.width != measuredBadgeWidthPx) {
                                measuredBadgeWidthPx = size.width
                            }
                            if (size.height > 0 && size.height != measuredBadgeHeightPx) {
                                measuredBadgeHeightPx = size.height
                            }
                        },
            )
            AnimatedContent(
                targetState = isFastPlayback,
                transitionSpec = {
                    (
                        fadeIn(motionScheme.fastEffectsSpec()) +
                            scaleIn(initialScale = 0.88f, animationSpec = motionScheme.fastSpatialSpec())
                    ) togetherWith (
                        fadeOut(motionScheme.fastEffectsSpec()) +
                            scaleOut(targetScale = 0.88f, animationSpec = motionScheme.fastSpatialSpec())
                    ) using SizeTransform(clip = false)
                },
                contentAlignment = Alignment.Center,
                label = "PlayerSpeedSlot",
            ) { fast ->
                if (fast) {
                    FastPlaybackBadge(
                        label = VideoPlaybackSpeed.DOUBLE.label,
                        minWidth = matchedWidth,
                    )
                } else {
                    PlaybackSpeedMenu(
                        selectedSpeed = selectedSpeed,
                        onSpeedSelected = onSpeedSelected,
                        minWidth = matchedWidth,
                        onMeasuredWidth = { width ->
                            if (width > 0 && width != measuredMenuWidthPx) {
                                measuredMenuWidthPx = width
                            }
                        },
                        onMeasuredHeight = { height ->
                            if (height > 0 && height != measuredMenuHeightPx) {
                                measuredMenuHeightPx = height
                            }
                        },
                    )
                }
            }
        }
    } else {
        Box(
            modifier = modifier.defaultMinSize(minHeight = PLAYER_CONTROL_MIN_HEIGHT),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedFastPlaybackBadge(visible = isFastPlayback) {
                FastPlaybackBadge(
                    label = VideoPlaybackSpeed.DOUBLE.label,
                    minWidth = SPEED_SLOT_MIN_WIDTH,
                )
            }
        }
    }
}

@Composable
private fun FastPlaybackBadge(
    label: String,
    modifier: Modifier = Modifier,
    minWidth: Dp = SPEED_SLOT_MIN_WIDTH,
) {
    val speedLabel = stringResource(R.string.media_playback_speed)
    Row(
        modifier =
            modifier
                .defaultMinSize(minWidth = minWidth, minHeight = 36.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = speedLabel
                    stateDescription = label
                }.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FAIcon(
            FontAwesomeIcons.Solid.Forward,
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            label,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

@Composable
private fun PlaybackSpeedMenu(
    selectedSpeed: VideoPlaybackSpeed,
    onSpeedSelected: (VideoPlaybackSpeed) -> Unit,
    minWidth: Dp = SPEED_SLOT_MIN_WIDTH,
    onMeasuredWidth: (Int) -> Unit = {},
    onMeasuredHeight: (Int) -> Unit = {},
) {
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.media_playback_speed)
    // 第 10 项：倍速菜单改造为 COUI 单选列表菜单，锚定在倍速按钮下方。
    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    Box {
        TextButton(
            onClick = { menuAnchor.open { expanded = true } },
            // 倍速按钮紧凑化：去掉默认大水平内边距与最小宽度，进度条左侧空间更多。
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 1.dp)
                    .couiMenuAnchor(menuAnchor)
                    .semantics {
                        contentDescription = label
                        stateDescription = selectedSpeed.label
                    },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(selectedSpeed.label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
        }
        dev.dimension.flare.ui.component.CouiChoiceMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = VideoPlaybackSpeed.entries.map { it to it.label },
            selectedKey = selectedSpeed,
            onSelect = { speed ->
                onSpeedSelected(speed)
                expanded = false
            },
            anchor = menuAnchor,
        )
    }
}

@Composable
private fun VideoGestureOverlay(
    player: ExoPlayer,
    onClick: () -> Unit,
    onFastPlaybackChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnFastPlaybackChanged by rememberUpdatedState(onFastPlaybackChanged)
    var seekFeedback by remember { mutableStateOf<SeekFeedback?>(null) }
    var seekFeedbackVersion by remember { mutableIntStateOf(0) }
    var fastPlaybackWasPlaying by remember { mutableStateOf(false) }
    var isFastPlayback by remember { mutableStateOf(false) }

    fun showSeekFeedback(feedback: SeekFeedback) {
        seekFeedback = feedback
        seekFeedbackVersion += 1
    }

    fun beginFastPlayback() {
        if (isFastPlayback) return
        fastPlaybackWasPlaying = player.isPlaying
        if (!player.isPlaying) {
            player.play()
        }
        isFastPlayback = true
        currentOnFastPlaybackChanged(true)
    }

    fun endFastPlayback() {
        if (!isFastPlayback) return
        if (!fastPlaybackWasPlaying) {
            player.pause()
        }
        isFastPlayback = false
        currentOnFastPlaybackChanged(false)
    }

    LaunchedEffect(seekFeedbackVersion) {
        if (seekFeedbackVersion > 0) {
            delay(SEEK_FEEDBACK_VISIBLE_MS)
            seekFeedback = null
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { endFastPlayback() }
    androidx.compose.runtime.DisposableEffect(player) {
        onDispose {
            if (isFastPlayback) {
                currentOnFastPlaybackChanged(false)
            }
        }
    }

    Box(
        modifier =
            modifier
                .pointerInput(player) {
                    detectTapGestures(
                        onTap = {
                            currentOnClick()
                        },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) {
                                player.seekBy(-SEEK_INTERVAL_MS)
                                showSeekFeedback(SeekFeedback.Backward)
                            } else {
                                player.seekBy(SEEK_INTERVAL_MS)
                                showSeekFeedback(SeekFeedback.Forward)
                            }
                        },
                        onLongPress = {},
                        onPress = {
                            var longPressStarted = false
                            coroutineScope {
                                val longPressJob =
                                    launch {
                                        delay(LONG_PRESS_DELAY_MS)
                                        longPressStarted = true
                                        beginFastPlayback()
                                    }
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    longPressJob.cancel()
                                    if (longPressStarted) {
                                        endFastPlayback()
                                    }
                                }
                            }
                        },
                    )
                },
    ) {
        SeekFeedbackOverlay(seekFeedback)
    }
}

@Composable
private fun SeekFeedbackOverlay(feedback: SeekFeedback?) {
    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        AnimatedVisibility(
            visible = feedback == SeekFeedback.Backward,
            modifier =
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 56.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SeekFeedbackContent(SeekFeedback.Backward)
        }
        AnimatedVisibility(
            visible = feedback == SeekFeedback.Forward,
            modifier =
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 56.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            SeekFeedbackContent(SeekFeedback.Forward)
        }
    }
}

@Composable
private fun SeekFeedbackContent(feedback: SeekFeedback) {
    Column(
        modifier =
            Modifier
                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FAIcon(
            when (feedback) {
                SeekFeedback.Backward -> FontAwesomeIcons.Solid.Backward
                SeekFeedback.Forward -> FontAwesomeIcons.Solid.Forward
            },
            contentDescription =
                stringResource(
                    when (feedback) {
                        SeekFeedback.Backward -> R.string.seek_backward_5_seconds
                        SeekFeedback.Forward -> R.string.seek_forward_5_seconds
                    },
                ),
            modifier = Modifier.size(32.dp),
            tint = Color.White,
        )
        Text(
            "5s",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private enum class SeekFeedback {
    Backward,
    Forward,
}

private fun ExoPlayer.seekBy(offsetMs: Long) {
    val durationMs = duration.takeIf { it > 0L && it != C.TIME_UNSET }
    val targetMs = currentPosition + offsetMs
    seekTo(
        if (durationMs != null) {
            targetMs.coerceIn(0L, durationMs)
        } else {
            targetMs.coerceAtLeast(0L)
        },
    )
}

private const val SEEK_INTERVAL_MS = 5_000L
private const val LONG_PRESS_DELAY_MS = 350L
private const val SEEK_FEEDBACK_VISIBLE_MS = 450L
private const val NORMAL_PLAYBACK_SPEED = 1f
private const val FAST_PLAYBACK_SPEED = 2f
private const val MEDIA_VIEWER_PRESENTER_KEY = "media_viewer"

internal class ViewerImageLoad {
    var fraction by mutableStateOf<Float?>(null)
    var finished by mutableStateOf(false)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ImageLoadingIndicator(
    pending: Boolean,
    progress: () -> Float?,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(pending) {
        if (pending) delay(300)
        visible = pending
    }
    // 第 1 项：图片查看器加载改用 COUI 锥光进度条，横置于顶栏下方，
    // 与首页下拉刷新同一套光形；progress 有值时按实际下载比例推进。
    androidx.compose.animation.AnimatedVisibility(
        visible = visible && pending,
        enter = androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.fadeOut(),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val loop =
            androidx.compose.animation.core.rememberInfiniteTransition(label = "mediaLoadingConic")
        val loopProgress by
            loop.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    androidx.compose.animation.core.infiniteRepeatable(
                        androidx.compose.animation.core.tween(
                            durationMillis = 1400,
                            easing = androidx.compose.animation.core.LinearEasing,
                        ),
                    ),
                label = "mediaLoadingConicProgress",
            )
        val actualProgress = progress() ?: loopProgress
        dev.dimension.flare.ui.component.CouiConicRefreshBar(
            progress = actualProgress,
            playing = true,
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            trackColor = androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
            modifier = Modifier.fillMaxWidth().height(28.dp),
        )
    }
}

@Composable
private fun PrefetchAdjacentMediaEffect(media: UiMedia) {
    val imageTarget = if (media is UiMedia.Video) media.preview else media
    if (imageTarget != null) {
        PrefetchViewerImage(imageTarget)
    }
    if (media is UiMedia.Video && media.kind == UiMedia.Video.Kind.Video) {
        PrefetchViewerVideoHead(media)
    }
}

@Composable
private fun PrefetchViewerImage(media: UiMedia) {
    val context = LocalPlatformContext.current
    val request =
        rememberMediaImageRequest(media, crossfade = false)
            .newBuilder()
            .size(Size.ORIGINAL)
            .build()
    LaunchedEffect(request) {
        // 放进 Coil 的全局调度队列；切页时不主动取消，保证滑到相邻页时命中内存/磁盘缓存。
        SingletonImageLoader.get(context).enqueue(request)
    }
}

@Composable
private fun PrefetchViewerVideoHead(media: UiMedia) {
    val cacheManager: Media3VideoCacheManager = koinInject()
    LaunchedEffect(media.url, media.downloadUrl, media.cacheKey, cacheManager) {
        withContext(Dispatchers.IO) {
            if (cacheManager.isFullyCached(media)) return@withContext
            val dataSource =
                try {
                    cacheManager.downloadingDataSourceFactory(media).createDataSourceForDownloading()
                } catch (_: Exception) {
                    return@withContext
                }
            try {
                dataSource.open(DataSpec.Builder().setUri(media.urlForDownload).build())
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (total < VIEWER_VIDEO_PREFETCH_BYTES) {
                    val read = dataSource.read(buffer, 0, buffer.size)
                    if (read <= 0) break
                    total += read
                }
            } catch (_: Exception) {
                // 预加载失败不打断查看器，真正播放时仍会正常请求。
            } finally {
                runCatching { dataSource.close() }
            }
        }
    }
}

private const val VIEWER_VIDEO_PREFETCH_BYTES = 2L * 1024L * 1024L

@Composable
internal fun ImageItem(
    media: UiMedia?,
    description: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    setLockPager: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onLoadError: () -> Unit = {},
    translating: Boolean = false,
    onOriginalLoad: ((ViewerImageLoad) -> Unit)? = null,
) {
    val loadingEffect by animateFloatAsState(
        targetValue = if (translating) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "Image translation loading",
    )
    val loadingDescription = stringResource(R.string.image_translation_loading)
    val currentOnLoadError by rememberUpdatedState(onLoadError)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentSetLockPager by rememberUpdatedState(setLockPager)
    val scope = rememberCoroutineScope()
    val zoomableState =
        rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = 10f))
    val imageState = rememberZoomableImageState(zoomableState)
    // 不能在组合期直接读 zoomFraction 当 LaunchedEffect 的 key：
    // 捏合/拖移时它每帧都在变，会以 60fps 重组整个图片子树（并重建手势 Modifier），
    // 表现为放大后画面持续抖动。改为 side-effect 里 snapshotFlow 监听，只在
    // 「是否锁定 pager」真正翻转时才回调。
    LaunchedEffect(zoomableState) {
        snapshotFlow { (zoomableState.zoomFraction ?: 0f) > 0.01f }
            .distinctUntilChanged()
            .collectLatest { locked ->
                // 松手时 zoomFraction 会先落在边界附近再稳定，立刻解锁 pager 会让
                // HorizontalPager 重新测量、画面跳一帧（表现为松手后短暂抖动）。
                // 退避一小段时间，期间若又捏合进来 collectLatest 会取消这次解锁。
                if (!locked) delay(160)
                currentSetLockPager(locked)
            }
    }
    // 用 derivedStateOf 而不是在组合期直接读 zoomFraction：后者会在每帧缩放时
    // 触发 ImageItem 整棵子树重组（并重建手势），是放大后抖动的元凶。
    val zoomedState = remember { derivedStateOf { (zoomableState.zoomFraction ?: 0f) > 0.01f } }
    BackHandler(
        enabled = zoomedState.value,
    ) {
        scope.launch {
            zoomableState.resetZoom()
        }
    }
    var imageAspect by remember { mutableFloatStateOf(0f) }
    var previousCacheKey by remember { mutableStateOf<MemoryCache.Key?>(null) }
    val currentMediaKey by rememberUpdatedState(media?.cacheKey)
    val baseRequest = rememberMediaImageRequest(media, crossfade = false)
    val load = remember(baseRequest) { ViewerImageLoad() }
    var requestEnded by remember(baseRequest) { mutableStateOf(false) }
    val trackDownload = onOriginalLoad != null && media?.isRemote == true
    val request =
        remember(baseRequest, trackDownload) {
            val requestedKey = media?.cacheKey
            baseRequest
                .newBuilder()
                .size(Size.ORIGINAL)
                .apply {
                    previousCacheKey?.let { placeholderMemoryCacheKey(it) }
                    if (trackDownload) onMediaDownloadProgress { load.fraction = it }
                }.listener(onError = { _, _ ->
                    if (requestedKey == currentMediaKey && baseRequest.data == media?.url) {
                        load.finished = true
                        requestEnded = true
                        currentOnLoadError()
                    }
                }, onSuccess = { _, result ->
                    if (requestedKey == currentMediaKey) {
                        previousCacheKey = result.memoryCacheKey
                        requestEnded = true
                        if (result.image.width > 0) imageAspect = result.image.height.toFloat() / result.image.width
                    }
                })
                .build()
        }
    val isLongImage = imageAspect > 19.5f / 9f
    val alignment = if (isLongImage) Alignment.TopCenter else Alignment.Center
    val contentScale = if (isLongImage) ContentScale.FillWidth else ContentScale.Fit
    if (onOriginalLoad != null) {
        val displayed = requestEnded && imageState.isImageDisplayed
        SideEffect {
            if (displayed) load.finished = true
            onOriginalLoad(load)
        }
    }

    Box(modifier) {
        ZoomableAsyncImage(
            model = request,
            contentDescription = description,
            state = imageState,
            modifier =
                Modifier
                    .matchParentSize()
                    // 仅在译文遮罩出现时挂模糊：常驻 blur 会在 transform 期间反复重栅格化，放大后抖动。
                    .then(if (loadingEffect > 0.01f) Modifier.blur((8 * loadingEffect).dp) else Modifier)
                    .alpha(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 1f else 1f - 0.2f * loadingEffect),
            contentScale = contentScale,
            alignment = alignment,
            onClick = {
                currentOnClick()
            },
            onLongClick = {
                currentOnLongClick()
            },
            onDoubleClick =
                remember(zoomableState) {
                    DoubleClickToZoomListener { state, centroid ->
                        val spec =
                            androidx.compose.animation.core.spring<Float>(
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
                            )
                        // 用 scaleMetadata.userZoom 判断是否已放大：它是「相对适配尺寸」的用户缩放倍率，
                        // 1f 即原始比例；zoomFraction 受最小/最大缩放区间影响，在 1x 恒为 0，判断不可靠。
                        val transformation = state.contentTransformation
                        val userZoom =
                            if (transformation.isSpecified) transformation.scaleMetadata.userZoom else 1f
                        if (userZoom > 1.02f) {
                            // 已放大：双击回到原比例，同时归位平移（resetZoom 会一并复位位移）。
                            state.resetZoom(animationSpec = spec)
                        } else {
                            state.zoomTo(
                                zoomFactor = 2f,
                                centroid = centroid,
                                animationSpec = spec,
                            )
                        }
                    }
                },
        )
        AnimatedVisibility(
            visible = translating || (media != null && !media.isRemote && !requestEnded),
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
        ) {
            LoadingIndicator(
                modifier = if (translating) Modifier.semantics { contentDescription = loadingDescription } else Modifier,
            )
        }
    }
}

@Composable
private fun rememberViewerPostStatus(ref: Route.Media.PostRef?): UiState<UiTimelineV2>? {
    if (ref == null) return null
    val state by producePresenter(key = "viewer_post_${ref.accountType}_${ref.statusKey}") {
        StatusPresenter(accountType = ref.accountType, statusKey = ref.statusKey).invoke()
    }
    return state.status
}

@Composable
private fun statusMediaPresenter(
    statusKey: MicroBlogKey,
    accountType: AccountType,
    preferVideo: Boolean = false,
) = run {
    val state =
        remember(accountType, statusKey, preferVideo) {
            StatusPresenter(accountType = accountType, statusKey = statusKey, forceRefresh = preferVideo)
        }.invoke()
    // Prevent media changes after the first successful load so the visible page stays stable.
    var firstMediaList by remember(accountType, statusKey, preferVideo) { mutableStateOf<UiState.Success<ImmutableList<UiMedia>>?>(null) }
    val computed: UiState<ImmutableList<UiMedia>> = when (val status = state.status) {
        is UiState.Success -> {
            val list = status.data.contentPostOrNull()?.images.orEmpty().toImmutableList()
            if (preferVideo && list.none { it is UiMedia.Video }) {
                UiState.Loading()
            } else {
                UiState.Success(list)
            }
        }
        is UiState.Error -> UiState.Error(status.throwable)
        is UiState.Loading -> UiState.Loading()
    }
    val medias = firstMediaList ?: computed
    if (firstMediaList == null && medias is UiState.Success) {
        SideEffect { firstMediaList = medias }
    }
    object {
        val status = state.status
        val medias = medias
    }
}

@OptIn(ExperimentalCoilApi::class)
@Composable
private fun mediaViewerPresenter(
    initialIndex: Int,
    scope: CoroutineScope = koinInject(),
    mediaDownloadManager: AndroidDownloadManager = koinInject(),
) = run {
    var showSheet by remember {
        mutableStateOf(false)
    }
    var showUi by remember {
        mutableStateOf(true)
    }
    var lockPager by remember {
        mutableStateOf(false)
    }
    var isLandscapeViewing by remember {
        mutableStateOf(false)
    }
    var originalOrientation: Int? by remember {
        mutableStateOf<Int?>(null)
    }
    var currentPage by remember {
        mutableIntStateOf(initialIndex)
    }
    object {
        val showUi = showUi
        val currentPage = currentPage
        val lockPager = lockPager
        val showSheet = showSheet
        val isLandscapeViewing = isLandscapeViewing
        val originalOrientation = originalOrientation

        fun setShowSheet(value: Boolean) {
            showSheet = value
        }

        fun setShowUi(value: Boolean) {
            if (!lockPager) {
                showUi = value
            }
        }

        fun setCurrentPage(value: Int) {
            currentPage = value
        }

        fun setLockPager(value: Boolean) {
            lockPager = value
        }

        fun setLandscapeViewing(value: Boolean) {
            isLandscapeViewing = value
        }

        fun setOriginalOrientation(value: Int?) {
            originalOrientation = value
        }

        fun save(
            data: UiMedia,
            fileName: String,
            context: Context,
        ) {
            when (data) {
                is UiMedia.Audio -> download(data, fileName, context)
                is UiMedia.Gif -> download(data, fileName, context)
                is UiMedia.Image -> saveImage(data, fileName, context)
                is UiMedia.Video -> download(data, fileName, context)
                is UiMedia.Ugoira -> scope.launch { mediaDownloadManager.saveUgoira(data, fileName) }
            }
        }

        fun saveAll(
            media: Map<String, UiMedia>,
            context: Context,
        ) {
            scope.launch {
                withContext(Dispatchers.Main) {
                    Toast
                        .makeText(
                            context,
                            context.getString(R.string.media_download_started),
                            Toast.LENGTH_SHORT,
                        ).show()
                }
                val result =
                    runCatching {
                        mediaDownloadManager.downloadAllMedia(media)
                    }.getOrNull()
                withContext(Dispatchers.Main) {
                    Toast
                        .makeText(
                            context,
                            context.getString(
                                if (result != null && result.failedFileNames.isEmpty()) {
                                    R.string.media_save_success
                                } else {
                                    R.string.media_save_fail
                                },
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                }
            }
        }

        fun shareMedia(
            data: UiMedia,
            fileName: String,
            context: Context,
        ) {
            when (data) {
                is UiMedia.Audio -> {}

                is UiMedia.Gif, is UiMedia.Image -> {
                    scope.launch {
                        shareImageMedia(
                            context = context,
                            media = data,
                            fileName = fileName,
                        )
                    }
                }

                is UiMedia.Video, is UiMedia.Ugoira -> {}
            }
        }

        fun download(
            media: UiMedia,
            fileName: String,
            context: Context,
        ) {
            scope.launch {
                mediaDownloadManager.downloadMedia(
                    media = media,
                    fileName = fileName,
                    callback =
                        object : AndroidDownloadManager.DownloadCallback {
                            override fun onDownloadStarted(downloadId: Long) {
                                scope.launch {
                                    withContext(Dispatchers.Main) {
                                        Toast
                                            .makeText(
                                                context,
                                                context.getString(R.string.media_download_started),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                    }
                                }
                            }

                            override fun onDownloadSuccess(downloadId: Long) {
                                scope.launch {
                                    withContext(Dispatchers.Main) {
                                        Toast
                                            .makeText(
                                                context,
                                                context.getString(R.string.media_save_success),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                    }
                                }
                            }

                            override fun onDownloadFailed(downloadId: Long) {
                                scope.launch {
                                    withContext(Dispatchers.Main) {
                                        Toast
                                            .makeText(
                                                context,
                                                context.getString(R.string.media_save_fail),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                    }
                                }
                            }
                        },
                )
            }
        }

        fun saveImage(
            media: UiMedia.Image,
            fileName: String,
            context: Context,
        ) {
            scope.launch {
                context.imageLoader.diskCache?.openSnapshot(media.cacheKey)?.use {
                    val byteArray = it.data.toFile().readBytes()
                    val success =
                        mediaDownloadManager.saveByteArray(
                            byteArray = byteArray,
                            fileName = fileName,
                        )
                    withContext(Dispatchers.Main) {
                        Toast
                            .makeText(
                                context,
                                context.getString(
                                    if (success) {
                                        R.string.media_save_success
                                    } else {
                                        R.string.media_save_fail
                                    },
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                } ?: run { download(media, fileName, context) }
            }
        }
    }
}


/**
 * 实况照片：先展示静帧封面（微博的 livephoto 视频首帧/大图），右上角打「实况」标记；
 * 点击后才播放动图部分，避免一进查看器就自动播、被当成普通视频。
 */
@Composable
private fun LivePhotoViewer(
    media: UiMedia.Video,
    onUiToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var playing by remember(media.url) { mutableStateOf(false) }
    Box(modifier = modifier) {
        if (!playing) {
            NetworkImage(
                model = media.livePhotoCover ?: media.thumbnailUrl.toUiImage(proxy = media.proxy),
                contentDescription = media.accessibleDescription(),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(50),
                modifier =
                    Modifier
                        .align(androidx.compose.ui.Alignment.TopEnd)
                        .padding(16.dp),
            ) {
                Text(
                    text = "实况",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clickable(onClick = {
                            playing = true
                            onUiToggle()
                        }),
            )
        } else {
            VideoPlayer(
                media = media,
                contentDescription = media.accessibleDescription(),
                modifier = Modifier.fillMaxSize(),
                aspectRatio = media.aspectRatio,
                autoPlay = true,
                playbackSpeed = 1f,
                onClick = { onUiToggle() },
                showControls = true,
                keepScreenOn = true,
                muted = false,
                contentScale = ContentScale.Fit,
                fullscreenLoadingIndicator = true,
            )
        }
    }
}

/**
 * 第 2 项：图片查看器多图圆点浮标。
 * 当前图对应的圆点直径略大、更亮，其余圆点更小更淡；数量过多时压缩间距避免溢出。
 */
@Composable
private fun ViewerMediaDotIndicator(
    total: Int,
    current: Int,
    modifier: Modifier = Modifier,
) {
    val dotSpacing = if (total > 8) 4.dp else 6.dp
    val activeSize = if (total > 8) 6.dp else 7.dp
    val inactiveSize = if (total > 8) 4.dp else 5.dp
    Row(
        modifier =
            modifier
                .padding(bottom = 2.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.28f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(dotSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { index ->
            val active = index == current
            Box(
                modifier =
                    Modifier
                        .size(if (active) activeSize else inactiveSize)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (active) 0.95f else 0.4f)),
            )
        }
    }
}

/** 多图帖子的下载目标。 */
private enum class ViewerDownloadTarget {
    Current,
    All,
}
