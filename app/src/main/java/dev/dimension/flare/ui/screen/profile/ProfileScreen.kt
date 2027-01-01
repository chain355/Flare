package dev.dimension.flare.ui.screen.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import dev.dimension.flare.ui.component.platform.couiMenuTouchAnchor
import dev.dimension.flare.ui.component.platform.rememberCouiMenuTouchAnchor
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.dimension.flare.ui.component.CouiFilledTonalButton as FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import com.itos.coui.backdrop.couiBackdrop
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Images
import compose.icons.fontawesomeicons.solid.Robot
import compose.icons.fontawesomeicons.solid.ShareNodes
import dev.dimension.flare.R
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.refreshSuspend
import dev.dimension.flare.data.model.VideoAutoplay
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.common.items
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.ErrorContent
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.FlareTopAppBar
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.NetworkImage
import dev.dimension.flare.ui.component.ProfileHeader
import dev.dimension.flare.ui.component.ProfileHeaderLoading
import dev.dimension.flare.ui.component.ProfileMenu
import dev.dimension.flare.ui.component.CouiRuntime
import dev.dimension.flare.ui.component.LocalFlareCouiBackdrop
import dev.dimension.flare.ui.component.ProfileTabsLoadingPlaceholder
import dev.dimension.flare.ui.component.flareGlassSurface
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.RichText
import dev.dimension.flare.ui.component.resolveText
import dev.dimension.flare.ui.component.adaptive.AdaptiveSplitLayout
import dev.dimension.flare.ui.component.adaptive.SplitPaneMode
import dev.dimension.flare.ui.component.adaptive.calculateProfileTitleAlpha
import dev.dimension.flare.ui.component.adaptive.rememberProfilePrimaryWidthStrategy
import dev.dimension.flare.ui.component.adaptive.rememberSplitPaneState
import dev.dimension.flare.ui.component.placeholder
import dev.dimension.flare.ui.component.platform.isBigScreen
import dev.dimension.flare.ui.component.status.AdaptiveCard
import dev.dimension.flare.ui.component.status.LazyStatusVerticalStaggeredGrid
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.component.status.MediaItem
import dev.dimension.flare.ui.component.status.StatusComponentDefaults
import dev.dimension.flare.ui.component.status.StatusPlaceholder
import dev.dimension.flare.ui.component.status.status
import dev.dimension.flare.ui.component.status.statusLoadingPlaceholders
import dev.dimension.flare.ui.model.ClickContext
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.model.UiRelation
import dev.dimension.flare.ui.model.UiText
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.contentPostOrNull
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.onError
import dev.dimension.flare.ui.model.onLoading
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.takeSuccessOr
import dev.dimension.flare.ui.presenter.home.TimelinePresenter
import dev.dimension.flare.ui.presenter.home.TimelineState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.profile.ProfileMedia
import dev.dimension.flare.ui.presenter.profile.ProfileMediaPresenter
import dev.dimension.flare.ui.presenter.profile.ProfileMediaState
import dev.dimension.flare.ui.presenter.profile.ProfilePresenter
import dev.dimension.flare.ui.presenter.profile.ProfileState
import dev.dimension.flare.ui.presenter.profile.ProfileWithUserNameAndHostPresenter
import dev.dimension.flare.ui.route.Route
import dev.dimension.flare.ui.screen.home.RegisterTabCallback
import dev.dimension.flare.ui.theme.isLightTheme
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import moe.tlaster.nestedscrollview.VerticalNestedScrollView
import moe.tlaster.nestedscrollview.rememberNestedScrollViewState
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun ProfileWithUserNameAndHostDeeplinkRoute(
    userName: String,
    host: String,
    accountType: AccountType,
    toEditAccountList: (userKey: MicroBlogKey) -> Unit,
    toSearchUserUsingAccount: (String, MicroBlogKey) -> Unit,
    toStartMessage: (MicroBlogKey) -> Unit,
    onFollowListClick: (userKey: MicroBlogKey) -> Unit,
    onFansListClick: (userKey: MicroBlogKey) -> Unit,
    onProfileInsightClick: (userKey: MicroBlogKey) -> Unit,
    onProfileShareClick: (userKey: MicroBlogKey) -> Unit,
    onBack: () -> Unit = {},
    showBackButton: Boolean = true,
    onMediaClick: (medias: List<UiMedia>, postRefs: List<Route.Media.PostRef>, index: Int, preview: String?) -> Unit,
) {
    val state by producePresenter(key = "acct_${accountType}_$userName@$host") {
        profileWithUserNameAndHostPresenter(
            userName = userName,
            host = host,
            accountType = accountType,
        )
    }
    state
        .onSuccess {
            ProfileScreen(
                accountType = accountType,
                toEditAccountList = {
                    toEditAccountList(it.key)
                },
                toSearchUserUsingAccount = toSearchUserUsingAccount,
                toStartMessage = toStartMessage,
                onFollowListClick = onFollowListClick,
                onFansListClick = onFansListClick,
                onProfileInsightClick = onProfileInsightClick,
                onProfileShareClick = onProfileShareClick,
                userKey = it.key,
                onBack = onBack,
                showBackButton = showBackButton,
                onMediaClick = onMediaClick,
            )
        }.onLoading {
            ProfileLoadingScreen(
                onBack = onBack,
            )
        }.onError {
            ProfileErrorScreen(
                onBack = onBack,
            )
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileErrorScreen(onBack: () -> Unit) {
    FlareScaffold(
        topBar = {
            FlareTopAppBar(
                title = {
                    Text(text = "Error")
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
            )
        },
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(it),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "Error")
        }
    }
}

@Composable
private fun ProfileLoadingScreen(onBack: () -> Unit) {
    val headerBackground = profileHeaderBackground(plainProfile = !isBigScreen())
    FlareScaffold {
        LazyColumn(
            contentPadding = it,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                ProfileHeaderLoading(
                    withStatusBarHeight = false,
                    modifier = Modifier.background(headerBackground),
                )
            }
            items(5) {
                StatusPlaceholder(
                    modifier = Modifier.padding(horizontal = StatusComponentDefaults.horizontalPadding),
                )
            }
        }
    }
}

@Composable
private fun profileHeaderBackground(plainProfile: Boolean): Color =
    if (plainProfile && isLightTheme()) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.Transparent
    }

@Composable
private fun profileWithUserNameAndHostPresenter(
    userName: String,
    host: String,
    accountType: AccountType,
) = run {
    remember(
        userName,
        host,
    ) {
        ProfileWithUserNameAndHostPresenter(
            userName = userName,
            host = host,
            accountType = accountType,
        )
    }.invoke().user
}

@OptIn(
    ExperimentalMaterial3Api::class,
)
@Composable
internal fun ProfileScreen(
    accountType: AccountType,
    toEditAccountList: () -> Unit,
    toSearchUserUsingAccount: (String, MicroBlogKey) -> Unit,
    toStartMessage: (MicroBlogKey) -> Unit,
    onFollowListClick: (userKey: MicroBlogKey) -> Unit,
    onFansListClick: (userKey: MicroBlogKey) -> Unit,
    onProfileInsightClick: (userKey: MicroBlogKey) -> Unit,
    onProfileShareClick: (userKey: MicroBlogKey) -> Unit,
    userKey: MicroBlogKey? = null,
    onBack: () -> Unit = {},
    showBackButton: Boolean = true,
    onMediaClick: (medias: List<UiMedia>, postRefs: List<Route.Media.PostRef>, index: Int, preview: String?) -> Unit,
) {
    val state by producePresenter(key = "${accountType}_$userKey") {
        profilePresenter(userKey = userKey, accountType = accountType)
    }
    val nestedScrollState = rememberNestedScrollViewState()
    var showBlockedProfileContent by remember(accountType, userKey) { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var activeTabRefresh by remember { mutableStateOf<suspend () -> Unit>({}) }
    val isBlockedProfile =
        state.state
            .relationState
            .takeSuccessOr(UiRelation())
            .blocking
    LaunchedEffect(isBlockedProfile) {
        if (!isBlockedProfile) {
            showBlockedProfileContent = false
        }
    }
    val splitState = rememberSplitPaneState(initialIsSplit = isBigScreen())
    val compactPageBackdrop =
        if (CouiRuntime.enabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            com.itos.coui.backdrop.rememberCouiBackdrop()
        } else {
            null
        }
    var compactHeaderHeight by remember { mutableStateOf(0) }
    val isSplit = splitState.mode.isSplit
    val profilePrimaryWidthStrategy = rememberProfilePrimaryWidthStrategy(horizontalPadding = 32.dp)
    val plainProfile = !isSplit
    val headerBackground = profileHeaderBackground(plainProfile)
    val tabSpacing = if (plainProfile) 0.dp else 8.dp
    val profileTabHeight =
        with(LocalDensity.current) {
            val height =
                MaterialTheme.typography.bodyLarge.lineHeight
                    .toDp() + 16.dp
            if (plainProfile) height.coerceAtLeast(48.dp) else height
        }
    val scrollBehavior =
        if (isSplit) {
            TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        } else {
            TopAppBarDefaults.pinnedScrollBehavior()
        }
    val scope = rememberCoroutineScope()
    FlareScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets =
            ScaffoldDefaults
                .contentWindowInsets
                .exclude(WindowInsets.statusBars),
        topBar = {
            val titleAlpha by remember(nestedScrollState, splitState) {
                derivedStateOf {
                    calculateProfileTitleAlpha(
                        offset = nestedScrollState.offset,
                        maxOffset = nestedScrollState.maxOffset,
                        isSplit = splitState.mode.isSplit,
                    )
                }
            }
            Box {
                if (!isSplit && LocalFlareCouiBackdrop.current == null) {
                    Column(
                        modifier =
                            Modifier
                                .graphicsLayer {
                                    alpha = titleAlpha
                                },
                    ) {
                        Spacer(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .windowInsetsTopHeight(WindowInsets.statusBars)
                                    .background(MaterialTheme.colorScheme.background),
                        )
                        Spacer(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .background(MaterialTheme.colorScheme.background),
                        )
                    }
                }
                FlareTopAppBar(
                    title = {
                        state.state.userState.onSuccess {
                            RichText(
                                text = it.name,
                                modifier =
                                    Modifier.graphicsLayer {
                                        alpha = titleAlpha
                                    },
                                maxLines = 1,
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        if (showBackButton) {
                            BackButton(onBack = onBack)
                        }
                    },
                    actions = {
                        // 去掉圆角矩形背景：顶栏按钮统一为凝光 TopAppBarButton（返回键同款）。
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (!isSplit) {
                                ProfileInsightAction(
                                    profileState = state.state,
                                    onClick = onProfileInsightClick,
                                )
                                ProfileShareAction(
                                    profileState = state.state,
                                    onClick = onProfileShareClick,
                                )
                                ProfileMenu(
                                    profileState = state.state,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                    },
                )
            }
        },
    ) { scaffoldPadding ->
        val onRefreshProfile: () -> Unit = {
            scope.launch {
                isRefreshing = true
                try {
                    activeTabRefresh()
                } finally {
                    isRefreshing = false
                }
            }
        }
        val tabAndPagerContent: @Composable (Dp, Boolean) -> Unit = { bottomInset, showInlineTabs ->
            if (isBlockedProfile && !showBlockedProfileContent) {
                BlockedProfileGate(
                    onShow = {
                        showBlockedProfileContent = true
                    },
                )
            } else {
                state.tabs.onLoading {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(tabSpacing),
                    ) {
                        ProfileTabsLoadingPlaceholder(
                            modifier = Modifier.background(headerBackground),
                            tabHeight = profileTabHeight,
                            verticalPadding = 0.dp,
                        )
                        LazyStatusVerticalStaggeredGrid(
                            contentPadding =
                                PaddingValues(
                                    top = 8.dp,
                                    bottom = 8.dp + bottomInset,
                                ),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            statusLoadingPlaceholders()
                        }
                    }
                }
                state.tabs.onError { error ->
                    ErrorContent(
                        error = error,
                        onRetry = state.state::retryTabs,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                state.pagerState.onSuccess { pagerState ->
                    state.tabs.onSuccess { tabs ->
                        val overlayTopPadding = if (!showInlineTabs && tabs.size > 1) profileTabHeight else 0.dp
                        Column(
                            verticalArrangement = Arrangement.spacedBy(tabSpacing),
                        ) {
                            if (showInlineTabs) {
                                ProfileTabRow(
                                    titles = tabs.map { it.name },
                                    currentPage = pagerState.currentPage,
                                    plainProfile = plainProfile,
                                    tabHeight = profileTabHeight,
                                    headerBackground = headerBackground,
                                    onTabSelected = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                                )
                            }
                            HorizontalPager(
                                state = pagerState,
                                key = { index ->
                                    tabs.getOrNull(index)?.id ?: "profile_tab_$index"
                                },
                            ) { index ->
                                val tab = tabs[index]
                                when (tab) {
                                    is ProfileTabItem.Media -> {
                                        val tabState = rememberProfileMediaTabState(tab)
                                        val data = tabState.mediaState
                                        val latestData = rememberUpdatedState(data)
                                        if (index == pagerState.currentPage) {
                                            LaunchedEffect(tab.id, index) {
                                                activeTabRefresh = {
                                                    latestData.value.refreshSuspend()
                                                }
                                            }
                                        }
                                        val gridState = rememberLazyStaggeredGridState()
                                        ProfileMediaTab(
                                            mediaState = data,
                                            state = gridState,
                                            contentTopPadding = overlayTopPadding,
                                            onItemClicked = { medias, postRefs, mediaIndex, preview ->
                                                onMediaClick(medias, postRefs, mediaIndex, preview)
                                            },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }

                                    is ProfileTabItem.Timeline -> {
                                        val tabState = rememberProfileTimelineTabState(tab)
                                        val data = tabState.listState
                                        val latestData = rememberUpdatedState(data)
                                        if (index == pagerState.currentPage) {
                                            LaunchedEffect(tab.id, index) {
                                                activeTabRefresh = {
                                                    latestData.value.refreshSuspend()
                                                }
                                            }
                                        }
                                        val listState = rememberLazyStaggeredGridState()
                                        if (index == pagerState.currentPage) {
                                            RegisterTabCallback(
                                                lazyListState = listState,
                                                onRefresh = {
                                                    scope.launch {
                                                        activeTabRefresh()
                                                    }
                                                },
                                            )
                                        }
                                        LazyStatusVerticalStaggeredGrid(
                                            state = listState,
                                            contentPadding =
                                                PaddingValues(
                                                    top = 8.dp + overlayTopPadding,
                                                    bottom = 8.dp + bottomInset,
                                                ),
                                            modifier = Modifier.fillMaxSize(),
                                        ) {
                                            status(data)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AdaptiveSplitLayout(
            primaryWidthStrategy = profilePrimaryWidthStrategy,
            state = splitState,
            contentPadding = scaffoldPadding,
            divider = { mode ->
                if (mode is SplitPaneMode.VerticalSplit && mode.gapHeight == 0.dp) {
                    HorizontalDivider()
                }
            },
            compactContent = { padding ->
                RefreshContainer(
                    modifier = Modifier.fillMaxSize(),
                    onRefresh = onRefreshProfile,
                    isRefreshing = isRefreshing,
                    indicatorPadding = padding,
                    content = {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // 正文采样节点：允许页面向顶栏下方滚动，供 COUI 顶栏渐变模糊取景。
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .then(
                                            if (compactPageBackdrop != null) {
                                                Modifier.couiBackdrop(compactPageBackdrop)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .background(MaterialTheme.colorScheme.background),
                            ) {
                                VerticalNestedScrollView(
                                    state = nestedScrollState,
                                    contentTopPadding = 0.dp,
                                    header = {
                                        Column(modifier = Modifier.fillMaxWidth().background(headerBackground)) {
                                            // 状态栏 + 顶栏区域：展示头图的 180° 倒置副本，作为顶栏渐变模糊的采样源。
                                            val banner =
                                                when (val userState = state.state.userState) {
                                                    is UiState.Success -> userState.data.banner
                                                    else -> null
                                                }
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .height(padding.calculateTopPadding())
                                                        .background(headerBackground),
                                            ) {
                                                if (banner != null) {
                                                    NetworkImage(
                                                        model = banner,
                                                        contentDescription = null,
                                                        modifier =
                                                            Modifier
                                                                .fillMaxSize()
                                                                .clipToBounds()
                                                                .graphicsLayer { rotationZ = 180f },
                                                    )
                                                }
                                            }
                                            Column(
                                                modifier =
                                                    Modifier
                                                        .fillMaxWidth()
                                                        .onSizeChanged { compactHeaderHeight = it.height },
                                            ) {
                                                ProfileHeader(
                                                    state = state.state,
                                                    includeStatusBarInset = false,
                                                    menu = {
                                                        Spacer(modifier = Modifier.width(screenHorizontalPadding))
                                                    },
                                                    onAvatarClick = {
                                                        state.state.userState.onSuccess {
//                                                            onMediaClick(it.avatar)
                                                        }
                                                    },
                                                    onBannerClick = {
                                                        state.state.userState.onSuccess {
//                                                            it.banner?.let { it1 -> onMediaClick(it1) }
                                                        }
                                                    },
                                                    isBigScreen = false,
                                                    useCard = false,
                                                    onFollowListClick = onFollowListClick,
                                                    onFansListClick = onFansListClick,
                                                )
                                                if (!isBlockedProfile || showBlockedProfileContent) {
                                                    state.state.tabs.onSuccess { tabs ->
                                                        if (tabs.size == 1) {
                                                            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    content = {
                                        tabAndPagerContent(padding.calculateBottomPadding(), false)
                                    },
                                )
                            }
                            // 分段选择器：跟随头部上移，到达顶栏下方后无缝吸顶，并用 COUI 原生模糊材质采样正文。
                            state.pagerState.onSuccess { pagerState ->
                                state.tabs.onSuccess { tabs ->
                                    if (tabs.size > 1) {
                                        val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = padding.calculateTopPadding())
                                                    .graphicsLayer {
                                                        // offset 为负值，向上滚动时从 headerHeight 平滑减小到 0 并吸顶。
                                                        translationY =
                                                            (compactHeaderHeight.toFloat() + nestedScrollState.offset)
                                                                .coerceAtLeast(0f)
                                                    },
                                        ) {
                                            if (compactPageBackdrop != null) {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .matchParentSize()
                                                            .flareGlassSurface(
                                                                backdrop = compactPageBackdrop,
                                                                isDark = isDark,
                                                                shape = RectangleShape,
                                                                blur = 24.dp,
                                                                tintColor = MaterialTheme.colorScheme.background.copy(alpha = 0.58f),
                                                                edgeColor = Color.Transparent,
                                                            ),
                                                )
                                            } else {
                                                Box(
                                                    modifier =
                                                        Modifier
                                                            .matchParentSize()
                                                            .background(headerBackground),
                                                )
                                            }
                                            ProfileTabRow(
                                                titles = tabs.map { it.name },
                                                currentPage = pagerState.currentPage,
                                                plainProfile = plainProfile,
                                                tabHeight = profileTabHeight,
                                                headerBackground = headerBackground,
                                                backdropOverride = compactPageBackdrop,
                                                onTabSelected = { index ->
                                                    scope.launch { pagerState.animateScrollToPage(index) }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                )
            },
            primaryPane = { mode, padding ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(padding)
                            .padding(bottom = 16.dp)
                            .padding(
                                horizontal = 16.dp,
                                vertical = if (mode is SplitPaneMode.VerticalSplit) 4.dp else 0.dp,
                            ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdaptiveCard {
                        ProfileHeader(
                            state = state.state,
                            menu = {
                                ProfileInsightAction(
                                    profileState = state.state,
                                    onClick = onProfileInsightClick,
                                )
                                ProfileShareAction(
                                    profileState = state.state,
                                    onClick = onProfileShareClick,
                                )
                                ProfileMenu(
                                    profileState = state.state,
                                    modifier =
                                        Modifier
                                            .padding(8.dp)
                                            .padding(top = 4.dp),
                                )
                            },
                            onAvatarClick = {
                                state.state.userState.onSuccess {
//                                    onMediaClick(it.avatar)
                                }
                            },
                            onBannerClick = {
                                state.state.userState.onSuccess {
//                                    it.banner?.let { it1 -> onMediaClick(it1) }
                                }
                            },
                            isBigScreen = true,
                            onFollowListClick = onFollowListClick,
                            onFansListClick = onFansListClick,
                        )
                    }
                }
            },
            secondaryPane = { _, padding ->
                val layoutDirection = LocalLayoutDirection.current
                RefreshContainer(
                    modifier = Modifier.fillMaxSize(),
                    onRefresh = onRefreshProfile,
                    isRefreshing = isRefreshing,
                    indicatorPadding = padding,
                    content = {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .padding(
                                        start = padding.calculateStartPadding(layoutDirection),
                                        top = padding.calculateTopPadding(),
                                        end = padding.calculateEndPadding(layoutDirection),
                                    ),
                        ) {
                            tabAndPagerContent(padding.calculateBottomPadding(), true)
                        }
                    },
                )
            },
        )
    }
}

@Composable
internal fun ProfileTabRow(
    titles: List<UiText>,
    currentPage: Int,
    plainProfile: Boolean,
    tabHeight: Dp,
    headerBackground: Color,
    backdropOverride: com.itos.coui.backdrop.CouiBackdrop? = null,
    onTabSelected: (Int) -> Unit,
) {
    if (titles.size <= 1) return
    val selectedIndex = minOf(currentPage, titles.lastIndex)
    // COUI 分段选择器：凝光胶囊滑动指示。
    dev.dimension.flare.ui.component.CouiTabRow(
        labels = titles.map { it.resolveText() },
        selectedIndex = selectedIndex,
        backdropOverride = backdropOverride,
        onSelected = onTabSelected,
    )
}

@Composable
private fun BlockedProfileGate(
    onShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = screenHorizontalPadding, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(id = R.string.profile_blocked_gate_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(id = R.string.profile_blocked_gate_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalButton(onClick = onShow) {
            Text(text = stringResource(id = R.string.profile_blocked_gate_show))
        }
    }
}

@Composable
private fun ProfileInsightAction(
    profileState: ProfileState,
    onClick: (MicroBlogKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!LocalTimelineAppearance.current.aiConfig.agent) {
        return
    }
    profileState.userState.onSuccess { profile ->
        IconButton(
            onClick = {
                onClick(profile.key)
            },
            modifier = modifier,
        ) {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.Robot,
                contentDescription = stringResource(id = R.string.profile_insight_title),
            )
        }
    }
}

@Composable
private fun ProfileShareAction(
    profileState: ProfileState,
    onClick: (MicroBlogKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    profileState.userState.onSuccess { profile ->
        IconButton(
            onClick = {
                onClick(profile.key)
            },
            modifier = modifier,
        ) {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.ShareNodes,
                contentDescription = stringResource(id = R.string.settings_post_action_family_share),
            )
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun ProfileMediaTab(
    mediaState: PagingState<ProfileMedia>,
    state: LazyStaggeredGridState,
    contentTopPadding: Dp = 0.dp,
    onItemClicked: (medias: List<UiMedia>, postRefs: List<Route.Media.PostRef>, index: Int, preview: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBigScreen = isBigScreen()
    val uriHandler = LocalUriHandler.current
    CompositionLocalProvider(
        LocalTimelineAppearance provides
            LocalTimelineAppearance.current.copy(
                videoAutoplay = VideoAutoplay.NEVER,
            ),
    ) {
        val size =
            if (isBigScreen) {
                240.dp
            } else {
                120.dp
            }
        LazyVerticalStaggeredGrid(
            modifier = modifier,
            state = state,
            columns = StaggeredGridCells.Adaptive(size),
            verticalItemSpacing = 8.dp,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = screenHorizontalPadding, end = screenHorizontalPadding, top = 8.dp + contentTopPadding, bottom = 8.dp),
        ) {
            items(
                mediaState,
                emptyContent = {
                    ListEmptyView(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        text = stringResource(R.string.empty_profile_media),
                        icon = FontAwesomeIcons.Solid.Images,
                    )
                },
                key = {
                    it.key
                },
                loadingContent = {
                    Box(
                        modifier =
                            Modifier
                                .size(120.dp)
                                .placeholder(true),
                    )
                },
            ) { item ->
                val media = item.media
                val mediaActionConfig = dev.dimension.flare.ui.component.status.LocalTimelineMediaActionConfig.current
                val menuAnchor = dev.dimension.flare.ui.component.platform.rememberCouiMenuTouchAnchor()
                var menuExpanded by remember { mutableStateOf(false) }
                val openItem = {
                    item.status.contentPostOrNull()?.let { content ->
                        when (content.mediaClickPolicy) {
                            UiTimelineV2.Post.MediaClickPolicy.OpenStatusMedia -> {
                                val success = mediaState as? PagingState.Success<ProfileMedia>
                                val seenStatusKeys = mutableSetOf<MicroBlogKey>()
                                val allMedias = mutableListOf<UiMedia>()
                                val allPostRefs = mutableListOf<Route.Media.PostRef>()
                                if (success != null) {
                                    for (i in 0 until success.itemCount) {
                                        val loaded = success.peek(i) ?: continue
                                        if (seenStatusKeys.add(loaded.statusKey)) {
                                            loaded.status.contentPostOrNull()?.let { post ->
                                                val images = post.images
                                                if (images.isNotEmpty()) {
                                                    allMedias.addAll(images)
                                                    val ref = Route.Media.PostRef(post.statusKey, post.accountType)
                                                    allPostRefs.addAll(List(images.size) { ref })
                                                }
                                            }
                                        }
                                    }
                                }
                                if (allMedias.isEmpty()) {
                                    allMedias.add(media)
                                    allPostRefs.add(Route.Media.PostRef(content.statusKey, content.accountType))
                                }
                                val globalIndex =
                                    allMedias
                                        .indexOfFirst { it.url == media.url }
                                        .takeIf { it >= 0 } ?: item.index.coerceIn(0, allMedias.lastIndex)
                                onItemClicked(
                                    allMedias,
                                    allPostRefs,
                                    globalIndex,
                                    when (media) {
                                        is UiMedia.Image -> media.previewUrl
                                        is UiMedia.Video -> media.thumbnailUrl
                                        is UiMedia.Gif -> media.previewUrl
                                        is UiMedia.Ugoira -> media.previewUrl
                                        else -> null
                                    },
                                )
                            }

                            UiTimelineV2.Post.MediaClickPolicy.OpenPostClickEvent -> {
                                content.onClicked.invoke(
                                    ClickContext(launcher = uriHandler::openUri),
                                )
                            }
                        }
                    }
                }
                BoxWithConstraints {
                    val maxMediaHeight = maxWidth * 21 / 9
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .couiMenuTouchAnchor(menuAnchor)
                                .combinedClickable(
                                    onClick = { openItem() },
                                    onLongClick = {
                                        if (mediaActionConfig != null) menuExpanded = true
                                    },
                                ),
                    ) {
                        MediaItem(
                            media = media,
                            showCountdown = false,
                            modifier =
                                Modifier
                                    .heightIn(max = maxMediaHeight)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clipToBounds(),
                        )
                        if (mediaActionConfig != null) {
                            dev.dimension.flare.ui.component.status.TimelineMediaDropdownMenu(
                                expanded = menuExpanded,
                                media = media,
                                showDownloadAll = false,
                                mediaActionConfig = mediaActionConfig,
                                anchor = menuAnchor,
                                onDismissRequest = { menuExpanded = false },
                                onAction = { action ->
                                    menuExpanded = false
                                    item.status.contentPostOrNull()?.let { post ->
                                        mediaActionConfig.handler.handle(post, media, action)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberProfileTimelineTabState(tab: ProfileTabItem.Timeline): TimelineState {
    val state by producePresenter(key = "profile_timeline_${tab.id}") {
        remember(tab.id) { tab.presenter }.invoke()
    }
    return state
}

@Composable
private fun rememberProfileMediaTabState(tab: ProfileTabItem.Media): ProfileMediaState {
    val state by producePresenter(key = "profile_media_${tab.id}") {
        remember(tab.id) { tab.presenter }.invoke()
    }
    return state
}

@Composable
private fun profilePresenter(
    userKey: MicroBlogKey?,
    accountType: AccountType,
) = run {
    val state =
        remember(userKey) {
            ProfilePresenter(
                userKey = userKey,
                accountType = accountType,
            )
        }.invoke()

    val tabs =
        state.tabs.map {
            it.map {
                when (it) {
                    is ProfileState.Tab.Timeline -> {
                        ProfileTabItem.Timeline(
                            id = it.id,
                            name = it.name,
                            presenter = it.presenter,
                        )
                    }

                    is ProfileState.Tab.Media -> {
                        ProfileTabItem.Media(
                            id = it.id,
                            name = it.name,
                            presenter = it.presenter,
                        )
                    }
                }
            }
        }

    val pagerState =
        state.tabs.map { tabs ->
            rememberPagerState { tabs.size }
        }

    object {
        val state = state
        val tabs = tabs
        val pagerState = pagerState
    }
}

private sealed interface ProfileTabItem {
    val id: String
    val name: UiText

    data class Timeline(
        override val id: String,
        override val name: UiText,
        val presenter: TimelinePresenter,
    ) : ProfileTabItem

    data class Media(
        override val id: String,
        override val name: UiText,
        val presenter: ProfileMediaPresenter,
    ) : ProfileTabItem
}
