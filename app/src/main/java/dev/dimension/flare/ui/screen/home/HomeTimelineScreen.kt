package dev.dimension.flare.ui.screen.home


import dev.dimension.flare.ui.component.TabRowIndicator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.dimension.flare.ui.component.CouiPrimaryButton as Button
import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import dev.dimension.flare.ui.component.CouiAvatarTopBarButton
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.DpOffset
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import compose.icons.FontAwesomeIcons
import com.itos.coui.menu.couiMenuAnchor
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.AnglesUp
import compose.icons.fontawesomeicons.solid.Bars
import compose.icons.fontawesomeicons.solid.Check
import compose.icons.fontawesomeicons.solid.Sliders
import compose.icons.fontawesomeicons.solid.TableList
import dev.dimension.flare.R
import dev.dimension.flare.ui.screen.settings.rememberDiagnosticsExportAction
import dev.dimension.flare.common.onSuccess
import dev.dimension.flare.data.datastore.model.TimelineAutoRefreshInterval
import dev.dimension.flare.data.model.BottomBarBehavior
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.data.model.tab.UiTimelineTabItem
import dev.dimension.flare.data.repository.GallerySeenImageRepository
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.ui.model.UiTimelineV2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import dev.dimension.flare.data.model.tab.resolveTimelineAppearance
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.FlareTopAppBar
import dev.dimension.flare.ui.component.Glassify
import dev.dimension.flare.ui.component.LocalAppSettings
import dev.dimension.flare.ui.component.LocalBottomBarShowing
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.TabIcon
import dev.dimension.flare.data.model.IconType
import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.component.adaptive.LocalAdaptiveSplitEnabled
import dev.dimension.flare.ui.component.platform.LocalWindowSizeClass
import dev.dimension.flare.ui.component.platform.WindowSizeClass
import dev.dimension.flare.ui.component.platform.isBigScreen
import dev.dimension.flare.ui.component.platform.isCompatScreen
import dev.dimension.flare.ui.component.status.AdaptiveCard
import dev.dimension.flare.ui.component.status.LazyStatusVerticalStaggeredGrid
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.component.status.status
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.onError
import dev.dimension.flare.ui.model.onLoading
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.model.takeSuccessOr
import dev.dimension.flare.ui.presenter.HomeTimelineWithTabsPresenter
import dev.dimension.flare.ui.presenter.home.DeepLinkPresenter
import dev.dimension.flare.ui.presenter.home.LoggedInPresenter
import dev.dimension.flare.ui.presenter.home.LoggedInState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.rememberTimelineItemPresenterWithLazyListState
import dev.dimension.flare.ui.route.Route
import dev.dimension.flare.ui.route.Router
import dev.dimension.flare.ui.theme.isLightTheme
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import moe.tlaster.precompose.molecule.producePresenter
import dev.dimension.flare.ui.component.Text as FlareText
import dev.dimension.flare.ui.component.resolveText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
internal fun HomeTimelineScreen(
    toQuickMenu: () -> Unit,
    toLogin: () -> Unit,
    toTabSettings: () -> Unit,
    uriHandler: UriHandler,
    toCompose: (Route.Compose) -> Unit = {},
) {
    val state by producePresenter(key = "home_timeline") {
        timelinePresenter()
    }
    val scope = rememberCoroutineScope()
    if (LocalGlobalAppearance.current.deckMode && isBigScreen()) {
        LazyRow(
            modifier =
                Modifier
                    .consumeWindowInsets(
                        WindowInsets.systemBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal),
                    ),
            contentPadding =
                WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal)
                    .asPaddingValues(),
        ) {
            state.tabState.onSuccess { tabs ->
                if (tabs.isEmpty()) {
                    item { HomeTabsEmpty(toTabSettings, Modifier.fillParentMaxSize().windowInsetsPadding(WindowInsets.systemBars)) }
                }
                items(tabs) { tab ->
                    val tabItemState by producePresenter("tabItemState_${tab.id}") {
                        val backStack =
                            remember {
                                mutableStateListOf<Route>(Route.DeckTimeline(tab.id))
                            }
                        val routeHandler =
                            remember {
                                DeckRouteHandlerHolder { route -> backStack.add(route) }
                            }
                        val state =
                            DeepLinkPresenter(
                                onRoute = {
                                    Route.from(it)?.let { route ->
                                        routeHandler.onRoute.invoke(route)
                                    }
                                },
                                onLink = {
                                    uriHandler.openUri(it)
                                },
                            ).invoke()
                        object : DeepLinkPresenter.State by state {
                            val backStack = backStack
                            val routeHandler = routeHandler
                        }
                    }
                    val navigateFromDeck: (Route) -> Unit = { route ->
                        when (route) {
                            is Route.TabSettings -> {
                                toTabSettings.invoke()
                            }

                            is Route.ServiceSelect.Selection -> {
                                toLogin.invoke()
                            }

                            is Route.Compose -> {
                                toCompose.invoke(route)
                            }

                            else -> {
                                tabItemState.backStack.add(route)
                            }
                        }
                    }
                    androidx.compose.runtime.SideEffect {
                        tabItemState.routeHandler.onRoute = navigateFromDeck
                    }
                    CompositionLocalProvider(
                        LocalUriHandler provides
                            remember(tabItemState) {
                                object : UriHandler {
                                    override fun openUri(uri: String) {
                                        tabItemState.handle(uri)
                                    }
                                }
                            },
                        LocalWindowSizeClass provides WindowSizeClass.Compact,
                        LocalAdaptiveSplitEnabled provides false,
                    ) {
                        Row {
                            Router(
                                modifier =
                                    Modifier
                                        .fillMaxHeight()
                                        .width(360.dp),
                                backStack = tabItemState.backStack,
                                openDrawer = {
                                    toQuickMenu.invoke()
                                },
                                navigate = navigateFromDeck,
                                onBack = {
                                    if (tabItemState.backStack.size > 1) {
                                        tabItemState.backStack.removeAt(tabItemState.backStack.lastIndex)
                                    }
                                },
                            )
                            if (tab != tabs.last()) {
                                VerticalDivider(
                                    modifier =
                                        Modifier
                                            .fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        val topAppBarScrollBehavior =
            if (LocalGlobalAppearance.current.bottomBarBehavior == BottomBarBehavior.AlwaysShow) {
                TopAppBarDefaults.pinnedScrollBehavior()
            } else {
                TopAppBarDefaults.enterAlwaysScrollBehavior()
            }
        FlareScaffold(
            topBar = {
                val appearance = LocalTimelineAppearance.current
                val backgroundColor = MaterialTheme.colorScheme.background
                val plainColor =
                    if (isLightTheme() && isCompatScreen()) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        backgroundColor
                    }
                val tabs = state.tabState.takeSuccess()
                val tabBackgroundColors =
                    remember(tabs, appearance, plainColor, backgroundColor) {
                        tabs
                            ?.map { tab ->
                                when (tab.resolveTimelineAppearance(appearance).timelineDisplayMode) {
                                    TimelineDisplayMode.Plain -> plainColor
                                    else -> backgroundColor
                                }
                            }.orEmpty()
                    }
                val pagerState = state.pagerState.takeSuccess()
                val color by remember(pagerState, tabBackgroundColors, backgroundColor) {
                    derivedStateOf {
                        if (pagerState == null || tabBackgroundColors.isEmpty()) {
                            backgroundColor
                        } else {
                            val pagePosition =
                                (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                    .coerceIn(0f, tabBackgroundColors.lastIndex.toFloat())
                            val startIndex = pagePosition.toInt().coerceIn(0, tabBackgroundColors.lastIndex)
                            val endIndex = (startIndex + 1).coerceAtMost(tabBackgroundColors.lastIndex)
                            val fraction = (pagePosition - startIndex).coerceIn(0f, 1f)
                            lerp(
                                tabBackgroundColors[startIndex],
                                tabBackgroundColors[endIndex],
                                fraction,
                            )
                        }
                    }
                }
                val exportDiagnostics = rememberDiagnosticsExportAction()
                val avatarHaptic = LocalHapticFeedback.current
                // 长按头像导出日志：触发即给一次长按反馈，避免「按下去没反应、只有 Toast 后才知道成功」。
                val onAvatarLongClick: () -> Unit = {
                    avatarHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    exportDiagnostics()
                }
                FlareTopAppBar(
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = color,
                            scrolledContainerColor = color,
                            actionIconContentColor = MaterialTheme.colorScheme.primary,
                        ),
                    title = {
                        state.pagerState.onSuccess { pagerState ->
                            state.tabState.onSuccess { tabs ->
                                if (tabs.any()) {
                                    if (tabs.size > 3) {
                                        HomeTabDropdown(
                                            tabs = tabs,
                                            selectedTabIndex =
                                                minOf(
                                                    pagerState.currentPage,
                                                    tabs.lastIndex,
                                                ),
                                            onTabSelected = { index ->
                                                scope.launch {
                                                    pagerState.scrollToPage(index)
                                                }
                                            },
                                        )
                                    } else {
                                        dev.dimension.flare.ui.component.CouiTabRow(
                                            labels = tabs.map { it.title.resolveText() },
                                            selectedIndex = minOf(
                                                pagerState.currentPage,
                                                tabs.lastIndex,
                                            ),
                                            onSelected = { index ->
                                                scope.launch {
                                                    pagerState.scrollToPage(index)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    },
                    scrollBehavior = topAppBarScrollBehavior,
                    navigationIcon = {
                        if (LocalBottomBarShowing.current) {
                            state.user
                                .onSuccess {
                                    CouiAvatarTopBarButton(
                                        onClick = {
                                            toQuickMenu.invoke()
                                        },
                                        contentDescription = stringResource(R.string.open_navigation_menu),
                                        // 长按首页头像：导出诊断日志（原「长按设置页标题」手势迁移到这里）。
                                        onLongClick = onAvatarLongClick,
                                    ) {
                                        AvatarComponent(
                                            it.avatar,
                                            // 凝光按钮内头像 22dp（按钮样式不动，按钮内部是 40dp 容器）。
                                            size = 22.dp,
                                            contentDescription = stringResource(R.string.open_navigation_menu),
                                        )
                                    }
                                }.onError {
                                    IconButton(
                                        onClick = {
                                            toQuickMenu.invoke()
                                        },
                                    ) {
                                        FAIcon(
                                            imageVector = FontAwesomeIcons.Solid.Bars,
                                            contentDescription = stringResource(R.string.open_navigation_menu),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }.onLoading {
                                    IconButton(
                                        onClick = {
                                            toQuickMenu.invoke()
                                        },
                                    ) {
                                        FAIcon(
                                            imageVector = FontAwesomeIcons.Solid.Bars,
                                            contentDescription = stringResource(R.string.open_navigation_menu),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                toTabSettings.invoke()
                            },
                        ) {
                            FAIcon(
                                imageVector = FontAwesomeIcons.Solid.Sliders,
                                contentDescription = stringResource(R.string.edit_tab_title),
                            )
                        }
                        if (state.isLoggedIn.takeSuccess() == false) {
                            TextButton(onClick = toLogin) {
                                Text(text = stringResource(id = R.string.login_button))
                            }
                        }
                    },
                )
            },
            modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
        ) { contentPadding ->
            state.pagerState.onSuccess { pagerState ->
                state.tabState.onSuccess tabs@{ tabState ->
                    if (tabState.isEmpty()) {
                        HomeTabsEmpty(toTabSettings, Modifier.fillMaxSize().padding(contentPadding))
                        return@tabs
                    }
                    LaunchedEffect(pagerState.currentPage >= tabState.size) {
                        if (pagerState.currentPage >= tabState.size) {
                            scope.launch {
                                pagerState.scrollToPage(0)
                            }
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        key = { index ->
                            tabState.getOrNull(index)?.id ?: "timeline_$index"
                        },
                    ) { index ->
                        val item = tabState.getOrNull(index)
                        if (item != null) {
                            val timelineAppearance = LocalTimelineAppearance.current
                            CompositionLocalProvider(
                                LocalTimelineAppearance provides
                                    remember(
                                        item.appearancePatch,
                                        timelineAppearance,
                                    ) {
                                        item.resolveTimelineAppearance(timelineAppearance)
                                    },
                            ) {
                                TimelineItemContent(
                                    item = item,
                                    contentPadding = contentPadding,
                                    // 页面容器必须拿满高度，否则瀑布流的滚动视口可能与父约束不一致导致无法滑动。
                                    modifier = Modifier.fillMaxSize(),
                                    changeLogState = state,
                                    isHomeTimeline = true,
                                    isCurrentlyVisible = pagerState.currentPage == index,
                                    autoRefreshInterval =
                                        LocalAppSettings.current.homeTimelineAutoRefreshInterval,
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
private fun HomeTabsEmpty(
    onAddTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        ListEmptyView(
            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            text = stringResource(R.string.empty_home_tabs),
            icon = FontAwesomeIcons.Solid.TableList,
        )
        TextButton(onClick = onAddTab) { Text(stringResource(R.string.tab_settings_add)) }
    }
}

@Composable
private fun HomeTabDropdown(
    tabs: List<UiTimelineTabItem>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedTab = tabs[selectedTabIndex]
    // COUI 菜单锚点：切换菜单锚定到标题行弹出（按按钮位置弹出）。
    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    // 第 4 项：不再把模糊采样层画在按钮外部。外部采样矩形与按钮形变无法严格绑定，
    // 拖动时必然露出矩形底；这里交回 COUI 原生次级胶囊材质（材质与按钮同层，形变一起走）。

    Box(
        modifier = Modifier.couiMenuAnchor(menuAnchor),
    ) {
        AnimatedContent(selectedTab) { selectedTab ->
            // 新版 COUI 原生次级胶囊按钮：图标 + 名称 + ↕ 箭头。
            // 采样源取当前页面正文（顶栏是透明浮层，正文已挂 couiBackdrop），保留实时模糊。
            val tabButtonBackdrop =
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    dev.dimension.flare.ui.component.LocalFlareCouiBackdrop.current
                } else {
                    null
                }
            com.itos.coui.button.Button(
                onClick = { menuAnchor.open { expanded = true } },
                dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                style = com.itos.coui.button.CouiButtonStyle.Secondary,
                themeTint = MaterialTheme.colorScheme.primary,
                backdrop = tabButtonBackdrop,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                modifier =
                    Modifier
                        // 与左侧头像按钮（COUI TopAppBarButton 40dp 容器）等高。
                        .height(40.dp)
                        .testTag("home-timeline-title")
                        .semantics { testTagsAsResourceId = true },
            ) {
                TabIcon(selectedTab, color = com.itos.coui.theme.LocalCouiContentColor.current)
                // 第 3 项：平台图标与平台名称之间固定 8dp。
                Spacer(modifier = Modifier.width(8.dp))
                FlareText(
                    selectedTab.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = com.itos.coui.theme.LocalCouiContentColor.current,
                )
                FAIcon(
                    imageVector = dev.dimension.flare.ui.component.CouiSelectArrowIcon,
                    contentDescription = null,
                    modifier = Modifier.size(width = 11.dp, height = 19.dp),
                )
            }
        }
        // COUI 单选列表菜单：选中项强调色胶囊高亮（系统「菜单」同款）。
        dev.dimension.flare.ui.component.CouiChoiceMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            items = tabs.mapIndexed { index, tab -> index to tab.title.resolveText() },
            selectedKey = selectedTabIndex,
            onSelect = { index -> onTabSelected(index) },
            anchor = menuAnchor,
            iconProvider = { index ->
                (tabs[index].platformIconOrNull())
                    ?.toImageVector()
            },
        )
    }
}

private const val MAX_SCROLLABLE_HOME_TABS = 10

@Composable
internal fun TimelineItemContent(
    item: UiTimelineTabItem,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    changeLogState: ChangeLogState? = null,
    isHomeTimeline: Boolean = false,
    isCurrentlyVisible: Boolean = true,
    autoRefreshInterval: TimelineAutoRefreshInterval = TimelineAutoRefreshInterval.DISABLED,
    lazyStaggeredGridState: LazyStaggeredGridState? = null,
) {
    // 与 1.9.41 一致：每次进入用新的 LazyStaggeredGridState，位置由页面自带的
    // 阅读位置书签（TimelineViewport / restorePosition）负责恢复。自建常驻 state 与
    // 自建锚点会和它抢，反而把位置丢掉。
    val gridState = lazyStaggeredGridState ?: rememberLazyStaggeredGridState()
    val isBigScreen = isBigScreen()
    val layoutDirection = LocalLayoutDirection.current
    val paddingWithStatusBar =
        PaddingValues(
            top =
                maxOf(
                    WindowInsets.safeContent.asPaddingValues().calculateTopPadding(),
                    contentPadding.calculateTopPadding(),
                ),
            bottom = contentPadding.calculateBottomPadding(),
            start = contentPadding.calculateStartPadding(layoutDirection),
            end = contentPadding.calculateEndPadding(layoutDirection),
        )
    val state =
        rememberTimelineItemPresenterWithLazyListState(
            item = item,
            isHomeTimeline = isHomeTimeline,
            lazyStaggeredGridState = gridState,
            leadingItemCount = if (changeLogState?.changeLog != null && changeLogState.shouldShowChangeLog.takeSuccessOr(false)) 1 else 0,
        )
    val latestState by rememberUpdatedState(state)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) {
                    latestState.reading?.savePosition()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(isCurrentlyVisible) {
        if (!isCurrentlyVisible) latestState.reading?.savePosition()
    }
    // 页面滑出组合时只保存阅读位置。不要再写锚点：分页加载/状态重建期间
    // 这份 Composition 的网格经常停在 0@0，会反复覆盖用户真正的位置。
    DisposableEffect(state) {
        onDispose {
            latestState.reading?.savePosition()
        }
    }
    LaunchedEffect(isHomeTimeline, autoRefreshInterval, isCurrentlyVisible, lifecycleOwner) {
        if (!isHomeTimeline || !isCurrentlyVisible || autoRefreshInterval == TimelineAutoRefreshInterval.DISABLED) {
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(autoRefreshInterval.minutes * 60_000L)
                if (!latestState.isRefreshing) {
                    latestState.refreshSuspend()
                }
            }
        }
    }
    if (isCurrentlyVisible) {
        RegisterTabCallback(
            lazyListState = state.lazyListState,
            onScrollToTop = state.reading?.let { { it.showLatest() } },
            canRefreshAtTop = state.reading?.isAtLatest != false,
            onRefresh = {
                state.refreshSync()
                changeLogState?.dismissChangeLog()
            },
        )
    }
    val scope = rememberCoroutineScope()
    // 「查看最新内容」只采样其背后的时间线列表，采样源与按钮互为兄弟，
    // 既不会自采样递归，也不会把按钮自身录进模糊层。
    val latestListBackdrop = com.itos.coui.backdrop.rememberCouiBackdrop(diagnosticName = "home-latest-list")
    // 第 2 项：「查看最新内容」改为页面内 COUI 胶囊浮层，底部中央、导航胶囊上方；
    // 是否显示只由「有新内容且未回到顶部」决定，不额外拦截列表滚动。
    val latestVisible by
        remember(state) {
            derivedStateOf {
                state.showNewToots && state.lazyListState.firstVisibleItemIndex > 0
            }
        }
    // 第 3 项：画廊布局下按图片链接去重，需在可组合上下文里读取布局模式。
    val galleryDedupeEnabled =
        LocalTimelineAppearance.current.timelineDisplayMode == TimelineDisplayMode.Gallery
    // 跨会话去重：画廊里加载过的图片链接写进私有目录的台账（cache.db），
    // 之后任何一天再转发的同图帖子都会被判定为重复，不再占格子。
    val gallerySeenRepository = koinInject<GallerySeenImageRepository>()
    var hiddenGalleryKeys by remember(item.id, item.contentSourceKey) { mutableStateOf(emptySet<String>()) }
    val galleryPagingSuccess = state.listState as? PagingState.Success
    val galleryLoadedCount = galleryPagingSuccess?.itemCount ?: 0
    LaunchedEffect(galleryDedupeEnabled, galleryPagingSuccess, galleryLoadedCount) {
        val paging = galleryPagingSuccess
        if (paging == null) {
            if (hiddenGalleryKeys.isNotEmpty()) hiddenGalleryKeys = emptySet()
            return@LaunchedEffect
        }
        // 取快照在组合线程完成，数据库查询与比对放到 IO。
        // 无论当前是画廊还是卡片/文字布局都记台账（看过就算看过），但只有画廊布局应用隐藏结果。
        val snapshot = (0 until paging.itemCount).mapNotNull { paging.peek(it) }
        val resolved =
            withContext(Dispatchers.IO) {
                gallerySeenRepository.resolveHiddenKeys(snapshot, screenKey = item.id)
            }
        hiddenGalleryKeys = if (galleryDedupeEnabled) resolved else emptySet()
    }
    RefreshContainer(
        modifier = modifier,
        onRefresh = {
            state.refreshSync()
            changeLogState?.dismissChangeLog()
        },
        isRefreshing = state.isRefreshing,
        indicatorPadding = paddingWithStatusBar,
        content = {
            LazyStatusVerticalStaggeredGrid(
                state = state.lazyListState,
                contentPadding = contentPadding,
                allowGalleryMode = true,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .semantics { testTagsAsResourceId = true }
                        .then(if (latestVisible) Modifier.couiBackdrop(latestListBackdrop) else Modifier)
                        .then(if (isCurrentlyVisible) Modifier.testTag("home-timeline-list") else Modifier),
            ) {
                changeLogState?.shouldShowChangeLog?.onSuccess {
                    changeLogState.changeLog?.let { changelog ->
                        if (it) {
                            item {
                                Column {
                                    AdaptiveCard {
                                        Column(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        horizontal = screenHorizontalPadding,
                                                    ).padding(top = 16.dp, bottom = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                stringResource(R.string.changelog_title),
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                stringResource(R.string.changelog_message),
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                            Text(changelog)
                                            Button(
                                                onClick = {
                                                    changeLogState.dismissChangeLog()
                                                },
                                            ) {
                                                Text(
                                                    stringResource(android.R.string.ok),
                                                )
                                            }
                                        }
                                    }
                                    if (!isBigScreen) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                status(
                    state.listState,
                    onLoadGap = state::loadGap,
                    // 第 3 项：只有画廊布局才做同图去重，卡片/纯文本布局保持原样。
                    dedupeGalleryImages = galleryDedupeEnabled,
                    hiddenGalleryKeys = if (galleryDedupeEnabled) hiddenGalleryKeys else emptySet(),
                )
            }
            if (latestVisible) {
                val ctx = LocalContext.current
                val newTootsText =
                    if (state.reading != null) {
                        stringResource(R.string.home_timeline_view_latest)
                    } else {
                        ctx.resources.getQuantityString(
                            R.plurals.home_timeline_new_toots,
                            state.newPostsCount,
                            state.newPostsCount,
                        )
                    }
                // 直接作为页面内浮层放在底部中央、导航胶囊上方：
                // 新版 COUI 原生次级胶囊按钮，采样源用列表本身（不含按钮自身），
                // 模糊 / 轮廓光 / 跟手形变都由原生组件负责，不再手工叠 graphicsLayer 位移。
                val latestBackdrop =
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        latestListBackdrop
                    } else {
                        null
                    }
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = contentPadding.calculateBottomPadding() + 32.dp)
                            .zIndex(1f),
                ) {
                    com.itos.coui.button.Button(
                        onClick = {
                            // 先让点击事件派发完，再切状态/滚动，避免在触摸回调里
                            // 同步移除浮层触发组合阶段重入。
                            scope.launch {
                                state.onNewTootsShown()
                                if (state.reading != null) {
                                    state.reading?.showLatest()
                                } else {
                                    state.lazyListState.scrollToItem(0)
                                }
                            }
                        },
                        dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                        style = com.itos.coui.button.CouiButtonStyle.Secondary,
                        themeTint = MaterialTheme.colorScheme.primary,
                        backdrop = latestBackdrop,
                    ) {
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.AnglesUp,
                            contentDescription = null,
                            tint = com.itos.coui.theme.LocalCouiContentColor.current,
                        )
                        androidx.compose.foundation.layout.Spacer(
                            androidx.compose.ui.Modifier.width(6.dp),
                        )
                        Text(
                            text = newTootsText,
                            maxLines = 1,
                            color = com.itos.coui.theme.LocalCouiContentColor.current,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun timelinePresenter() =
    run {
        val state = remember { HomeTimelineWithTabsPresenter() }.invoke()
        val loginState = remember { LoggedInPresenter() }.invoke()

        val pagerState =
            state.tabState.map { tabs ->
                val pager =
                    rememberPagerState(
                        initialPage = tabs.indexOfFirst { it.id == state.initialSelectedTabId }.coerceAtLeast(0),
                    ) { tabs.size }
                LaunchedEffect(pager, tabs) {
                    snapshotFlow { pager.settledPage }.collect { index ->
                        tabs.getOrNull(index)?.let { state.selectTab(it.id) }
                    }
                }
                pager
            }

        val changeLogState = changeLogPresenter()

        object :
            HomeTimelineWithTabsPresenter.State by state,
            LoggedInState by loginState,
            ChangeLogState by changeLogState {
            val pagerState = pagerState
        }
    }

/** 选项卡 + 平台图标：COUI 菜单只接受 ImageVector，材质图标直接转换，头像类返回 null。 */
private fun dev.dimension.flare.data.model.tab.UiTimelineTabItem.platformIconOrNull(): dev.dimension.flare.ui.model.UiIcon? =
    (icon as? IconType.Material)?.icon
private class DeckRouteHandlerHolder(
    var onRoute: (Route) -> Unit,
)
