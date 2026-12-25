package dev.dimension.flare.ui.component

import android.os.Build
import androidx.collection.MutableObjectList
import androidx.collection.mutableObjectListOf
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults.floatingToolbarVerticalNestedScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalWideNavigationRail
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.ExperimentalMaterial3AdaptiveNavigationSuiteApi
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuite
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteColors
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItemColors
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Pen
import dev.dimension.flare.R
import dev.dimension.flare.data.model.BottomBarBehavior
import dev.dimension.flare.data.model.BottomBarStyle
import dev.dimension.flare.ui.theme.segmentedShapes2
import com.itos.coui.backdrop.ProvideCouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.navigation.CouiNavigationBarAction
import com.itos.coui.navigation.CouiNavigationItem
import com.itos.coui.navigation.NavigationBar as CouiNavigationBar
import soup.compose.material.motion.animation.materialElevationScaleIn
import soup.compose.material.motion.animation.materialElevationScaleOut

val LocalBottomBarHeight = androidx.compose.runtime.staticCompositionLocalOf<Dp> { 0.dp }
val LocalBottomBarShowing = androidx.compose.runtime.staticCompositionLocalOf<Boolean> { false }

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalSharedTransitionApi::class,
)
@ExperimentalMaterial3AdaptiveNavigationSuiteApi
@Composable
fun NavigationSuiteScaffold2(
    navigationSuiteItems: NavigationSuiteScope2.() -> Unit,
    secondaryItems: NavigationSuiteScope2.() -> Unit,
    wideNavigationRailState: WideNavigationRailState,
    modifier: Modifier = Modifier,
    bottomBarAutoHideEnabled: Boolean = true,
    showFab: Boolean = true,
    onFabClicked: () -> Unit = {},
    layoutType: NavigationSuiteType =
        NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfoV2()),
    navigationSuiteColors: NavigationSuiteColors = NavigationSuiteDefaults.colors(),
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    railHeader: @Composable (ColumnScope.() -> Unit)? = null,
    footerItems: NavigationSuiteScope2.() -> Unit = {},
    /** 查看器等全屏页面隐藏底栏/侧栏，避免操作栏被导航胶囊遮挡。 */
    showNavigation: Boolean = true,
    content: @Composable () -> Unit = {},
) {
    var isPodcastShowing by remember { mutableStateOf(false) }
    var isBottomBarExpanded by remember { mutableStateOf(true) }
    // COUI 凝光材质采样源：底栏胶囊对正文内容实时取景，实现悬浮毛玻璃效果。
    // 安全模式（上次启动崩溃）下不创建采样源，底栏/侧栏自动回退 Material 外观。
    val couiBackdrop = if (CouiRuntime.enabled) rememberCouiBackdrop() else null
    val bottomBarStyle = LocalGlobalAppearance.current.bottomBarStyle
    val bottomBarBehavior = LocalGlobalAppearance.current.bottomBarBehavior
    val showBottomBarLabels = LocalGlobalAppearance.current.showBottomBarLabels
    val bottomBarHeight =
        remember(showBottomBarLabels) {
            if (showBottomBarLabels) {
                56.dp
            } else {
                48.dp
            }
        }
    val bottomBarState =
        remember(
            bottomBarStyle,
            bottomBarBehavior,
            isBottomBarExpanded,
            bottomBarAutoHideEnabled,
        ) {
            when (bottomBarStyle) {
                BottomBarStyle.Floating -> {
                    when (bottomBarBehavior) {
                        BottomBarBehavior.AlwaysShow -> {
                            BottomBarState.FloatingNormal
                        }

                        BottomBarBehavior.HideOnScroll -> {
                            if (!isBottomBarExpanded && bottomBarAutoHideEnabled) {
                                BottomBarState.FloatingHidden
                            } else {
                                BottomBarState.FloatingNormal
                            }
                        }

                        BottomBarBehavior.MinimizeOnScroll -> {
                            if (!isBottomBarExpanded && bottomBarAutoHideEnabled) {
                                BottomBarState.FloatingMinimized
                            } else {
                                BottomBarState.FloatingNormal
                            }
                        }
                    }
                }

                BottomBarStyle.Classic -> {
                    when (bottomBarBehavior) {
                        BottomBarBehavior.AlwaysShow -> {
                            BottomBarState.ClassicNormal
                        }

                        BottomBarBehavior.HideOnScroll -> {
                            if (!isBottomBarExpanded && bottomBarAutoHideEnabled) {
                                BottomBarState.ClassicHidden
                            } else {
                                BottomBarState.ClassicNormal
                            }
                        }

                        BottomBarBehavior.MinimizeOnScroll -> {
                            if (!isBottomBarExpanded && bottomBarAutoHideEnabled) {
                                BottomBarState.ClassicHidden
                            } else {
                                BottomBarState.ClassicNormal
                            }
                        }
                    }
                }
            }
        }
    Surface(
        // 不再挂 floatingToolbarVerticalNestedScroll：该连接器会把垂直滚动事件转发给底栏折叠逻辑，
        // 在 COUI 胶囊底栏（自带显隐动效）场景下会抢占首页时间线的滚动手势。
        modifier = modifier,
        color = containerColor,
        contentColor = contentColor,
    ) {
        val scope by rememberStateOfItems(navigationSuiteItems)
        val footerScope by rememberStateOfItems(footerItems)
        val secondaryScope by rememberStateOfItems(secondaryItems)

            Row {
                ModalWideNavigationRail(
                    hideOnCollapse = layoutType == NavigationSuiteType.NavigationBar,
                    state = wideNavigationRailState,
                    // 模态抽屉直角化：避免圆角裁剪导致毛玻璃面板四角缺失、边缘残缺。
                    collapsedShape = androidx.compose.ui.graphics.RectangleShape,
                    expandedShape = androidx.compose.ui.graphics.RectangleShape,
                    // 清零 rail 内置的窗口 insets：让凝光毛玻璃底铺满全高（含状态栏与导航条区域），
                    // 内容自身的安全区内边距由下方 Column 自行处理。
                    windowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
                    colors =
                        navigationSuiteColors.wideNavigationRailColors
                            .copy(
                                containerColor = Color.Transparent,
                                // 抽屉面板透明化：由 rail 内容自绘 COUI 凝光毛玻璃底。
                                modalContainerColor = Color.Transparent,
                                modalContentColor = contentColorFor(MaterialTheme.colorScheme.background),
                            ),
                    contentPadding =
                        if (layoutType == NavigationSuiteType.NavigationBar) {
                            // 模态抽屉：去除外边距，让凝光毛玻璃底铺满上下两边。
                            PaddingValues(0.dp)
                        } else {
                            PaddingValues(vertical = 16.dp)
                        },
                ) {
                val actualLayoutType =
                    if (layoutType == NavigationSuiteType.NavigationBar) {
                        NavigationSuiteType.NavigationDrawer
                    } else if (layoutType == NavigationSuiteType.NavigationRail) {
                        if (wideNavigationRailState.currentValue == WideNavigationRailValue.Expanded) {
                            NavigationSuiteType.WideNavigationRailExpanded
                        } else {
                            NavigationSuiteType.WideNavigationRailCollapsed
                        }
                    } else {
                        layoutType
                    }
                Column(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            // COUI 凝光抽屉面板（仅模态抽屉）：对正文施加半径 80 背景模糊的毛玻璃底。
                            // 毛玻璃置于滚动之前，铺满整栏高度且不随内容滚动。
                            .let {
                                if (layoutType == NavigationSuiteType.NavigationBar) {
                                    it.flareGlassSurface(
                                        backdrop = couiBackdrop,
                                        isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                                        shape = androidx.compose.ui.graphics.RectangleShape,
                                        blur = 30.dp,
                                    )
                                        // 均匀罩层：抹平毛玻璃因底部长格内容差异造成的四角模糊不均。
                                        .background(
                                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.22f),
                                        )
                                } else {
                                    it
                                }
                            }
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Bottom,
                                ),
                            )
                            .padding(vertical = 16.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(
                            if (layoutType == NavigationSuiteType.NavigationBar) {
                                0.dp
                            } else {
                                8.dp
                            },
                        ),
                ) {
                    // 平台/账号区单独滚动：平台多到超过一屏时只在平台区内部划屏，
                    // 底部「草稿箱/订阅管理/本地历史记录/设置」常驻，不会被滚走。
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement =
                            Arrangement.spacedBy(
                                if (layoutType == NavigationSuiteType.NavigationBar) {
                                    0.dp
                                } else {
                                    8.dp
                                },
                            ),
                    ) {
                        railHeader?.invoke(this)
                        if (layoutType != NavigationSuiteType.NavigationBar) {
                            NavigationSuiteItemGroup(
                                provider = scope,
                                layoutType = layoutType,
                                actualLayoutType = actualLayoutType,
                            )
                        }
                        if (wideNavigationRailState.currentValue == WideNavigationRailValue.Expanded) {
                            NavigationSuiteItemGroup(
                                provider = secondaryScope,
                                layoutType = layoutType,
                                actualLayoutType = actualLayoutType,
                            )
                            if (layoutType == NavigationSuiteType.NavigationBar) {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                    NavigationSuiteItemGroup(
                        provider = footerScope,
                        layoutType = layoutType,
                        actualLayoutType = actualLayoutType,
                    )
                }
            }
            Box {
                CompositionLocalProvider(
                    LocalBottomBarHeight provides
                        if (isPodcastShowing) {
                            bottomBarHeight
                        } else {
                            0.dp
                        } +
                        if (
                            scope.itemList.any { item ->
                                item is NavigationSuiteItem.DefaultItem && item.selected
                            } && layoutType == NavigationSuiteType.NavigationBar
                        ) {
                            when (bottomBarStyle) {
                                BottomBarStyle.Floating -> bottomBarHeight + 16.dp
                                BottomBarStyle.Classic -> bottomBarHeight + 8.dp
                            }
                        } else {
                            0.dp
                        } +
                        with(LocalDensity.current) {
                            WindowInsets.systemBars
                                .only(
                                    WindowInsetsSides.Bottom,
                                ).getBottom(this)
                                .toDp()
                        },
                    LocalBottomBarShowing provides (layoutType == NavigationSuiteType.NavigationBar),
                ) {
                    // COUI 底栏凝光材质的内容采样源（仅正文参与取景，底栏自身在采样层之外）。
                    // 同时为路由级弹层（分享面板、账号选择等）提供菜单/面板模糊采样源。
                    if (couiBackdrop != null) {
                        com.itos.coui.menu.ProvideCouiMenuBackdrop(backdrop = couiBackdrop) {
                            // 正文挂采样节点：底栏胶囊对正文实时取景（官方标准用法）。
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .couiBackdrop(couiBackdrop),
                            ) {
                                content.invoke()
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            content.invoke()
                        }
                    }
                }

                val isFloating =
                    remember(bottomBarState) {
                        when (bottomBarState) {
                            BottomBarState.FloatingNormal -> true
                            BottomBarState.FloatingMinimized -> true
                            BottomBarState.FloatingHidden -> true
                            BottomBarState.ClassicNormal -> false
                            BottomBarState.ClassicHidden -> false
                        }
                    }
                val isHidden =
                    remember(bottomBarState) {
                        when (bottomBarState) {
                            BottomBarState.FloatingNormal -> false
                            BottomBarState.FloatingMinimized -> false
                            BottomBarState.FloatingHidden -> true
                            BottomBarState.ClassicNormal -> false
                            BottomBarState.ClassicHidden -> true
                        }
                    }
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            ).let {
                                if (!isHidden) {
                                    if (isFloating) {
                                        it.padding(bottom = bottomBarHeight)
                                    } else {
                                        it.padding(bottom = bottomBarHeight + 24.dp, end = bottomBarHeight)
                                    }
                                } else {
                                    it
                                }
                            }.animateContentSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    PodcastFAB(
                        onVisibilityChanged = {
                            isPodcastShowing = it
                        },
                        modifier =
                            Modifier
                                .let {
                                    if (layoutType == NavigationSuiteType.NavigationBar) {
                                        it
                                    } else {
                                        it.windowInsetsPadding(
                                            WindowInsets.systemBars.only(
                                                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                            ),
                                        )
                                    }
                                },
                    )
                }

                // COUI 悬浮胶囊底栏（API 34+）：胶囊导航 + 右侧发帖 FAB 附件，
                // 凝光材质对正文实时取景形成悬浮毛玻璃，支持滚动缩放显隐。
                val couiDefaultItems = buildList {
                    for (index in 0 until scope.itemList.size) {
                        (scope.itemList[index] as? NavigationSuiteItem.DefaultItem)
                            ?.takeIf { it.couiIcon != null && (it.couiTitle != null || it.couiTitleRes != null) }
                            ?.let { add(it) }
                    }
                }
                val couiBarAvailable =
                    dev.dimension.flare.ui.component.CouiRuntime.enabled &&
                        Build.VERSION.SDK_INT >= 34 &&
                        layoutType == NavigationSuiteType.NavigationBar &&
                        couiDefaultItems.size == scope.itemList.size &&
                        couiDefaultItems.size > 0 &&
                        couiDefaultItems.any { it.selected }
                val couiBackdropOrNull = couiBackdrop
                if (couiBarAvailable && couiBackdropOrNull != null) {
                    val couiSelectedIndex = couiDefaultItems.indexOfFirst { it.selected }.coerceAtLeast(0)
                    androidx.compose.animation.AnimatedVisibility(
                        showNavigation && !isHidden,
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                    ) {
                        ProvideCouiBackdrop(backdrop = couiBackdropOrNull) {
                            // COUI NavigationBar 库对「已选中项」的点击在 couiNavigationReleaseTarget 中
                            // 返回 null，不会触发 onSelection，导致「单击回顶 / 双击刷新」失效。
                            // 这里在 Initial pass 观察点击落点（只观察不消费），命中已选中 tab 时补触发 reselect。
                            val onReselect = rememberUpdatedState {
                                couiDefaultItems.getOrNull(couiSelectedIndex)?.onClick?.invoke()
                            }
                            val reselectObserver =
                                Modifier.couiReselectObserver(
                                    itemCount = couiDefaultItems.size,
                                    selectedIndex = couiSelectedIndex,
                                    onReselect = { onReselect.value() },
                                )
                            // 不显式传 backdrop / renderer：底栏内部有多枚浮动表面，
                            // 传入单主体 renderer 会触发库内 require 直接崩溃（冷启动闪退）。
                            CouiNavigationBar(
                                modifier = Modifier.fillMaxWidth().then(reselectObserver),
                                // COUI 17.0.2：拖动跨项时触发系统触感（CLOCK_TICK）。
                                hapticFeedbackEnabled = true,
                                // COUI 17.0.2：不绘制选中态胶囊指示器。
                                showSelectionIndicator = false,
                                // COUI 17.0.2：纯图标模式（关闭底栏文字时隐藏标题、26dp 图标垂直居中）。
                                showLabels = showBottomBarLabels,
                                // 未选中态降低亮度（alpha 0.45），增强与选中态的区分度。
                                selectedColor =
                                    if (com.itos.coui.theme.CouiTheme.isDark) {
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f)
                                    } else {
                                        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.92f)
                                    },
                                unselectedColor =
                                    if (com.itos.coui.theme.CouiTheme.isDark) {
                                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f)
                                    } else {
                                        androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)
                                    },
                                items =
                                    couiDefaultItems.map { item ->
                                        CouiNavigationItem(
                                            title = item.couiTitle ?: stringResource(id = checkNotNull(item.couiTitleRes)),
                                            icon = checkNotNull(item.couiIcon),
                                        )
                                    },
                                selectedIndex = couiSelectedIndex,
                                rightAction =
                                    if (showFab) {
                                        CouiNavigationBarAction(
                                            icon = FontAwesomeIcons.Solid.Pen,
                                            contentDescription = stringResource(id = R.string.compose_title),
                                            onClick = onFabClicked,
                                        )
                                    } else {
                                        null
                                    },
                                onSelection = { index -> couiDefaultItems.getOrNull(index)?.onClick?.invoke() },
                            )
                        }
                    }
                } else androidx.compose.animation.AnimatedVisibility(
                    showNavigation &&
                        layoutType == NavigationSuiteType.NavigationBar &&
                        scope.itemList.any { item -> item is NavigationSuiteItem.DefaultItem && item.selected } &&
                        (
                            bottomBarState != BottomBarState.FloatingHidden &&
                                bottomBarState != BottomBarState.ClassicHidden
                        ),
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(),
                    ) {
                        SharedTransitionLayout(
                            modifier = Modifier.align(Alignment.BottomStart),
                        ) {
                            AnimatedContent(
                                bottomBarState,
                            ) { bottomBarState ->
                                BottomBar(
                                    state = bottomBarState,
                                    provider = scope,
                                    animatedVisibilityScope = this@AnimatedContent,
                                    showBottomBarLabels = showBottomBarLabels,
                                )
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            showFab,
                            modifier =
                                Modifier.align(
                                    if (bottomBarStyle == BottomBarStyle.Classic) {
                                        Alignment.BottomEnd
                                    } else {
                                        Alignment.CenterEnd
                                    },
                                ),
                            enter =
                                materialElevationScaleIn(
                                    initialAlpha = 0f,
                                ),
                            exit =
                                materialElevationScaleOut(
                                    targetAlpha = 0f,
                                ),
                        ) {
                            SharedTransitionLayout {
                                AnimatedContent(
                                    bottomBarState,
                                ) { bottomBarState ->
                                    BottomFab(
                                        state = bottomBarState,
                                        bottomBarHeight = bottomBarHeight,
                                        animatedVisibilityScope = this@AnimatedContent,
                                        onFabClicked = onFabClicked,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class BottomBarState {
    FloatingNormal,
    FloatingMinimized,
    FloatingHidden,
    ClassicNormal,
    ClassicHidden,
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.BottomFab(
    state: BottomBarState,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onFabClicked: () -> Unit,
    bottomBarHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val isFloating =
        remember(state) {
            when (state) {
                BottomBarState.FloatingNormal -> true
                BottomBarState.FloatingMinimized -> true
                BottomBarState.FloatingHidden -> true
                BottomBarState.ClassicNormal -> false
                BottomBarState.ClassicHidden -> false
            }
        }
    val isExpanded =
        remember(state) {
            when (state) {
                BottomBarState.FloatingNormal -> true
                BottomBarState.FloatingMinimized -> false
                BottomBarState.FloatingHidden -> true
                BottomBarState.ClassicNormal -> true
                BottomBarState.ClassicHidden -> true
            }
        }
    Glassify(
        onClick = onFabClicked,
        shape = CircleShape,
        shadowElevation = 8.dp,
        tonalElevation = 8.dp,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier =
            modifier
                .sharedElement(
                    rememberSharedContentState("compose_fab"),
                    animatedVisibilityScope = animatedVisibilityScope,
                ).padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ).windowInsetsPadding(
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                ).let {
                    if (isFloating) {
                        it
                    } else {
                        it.padding(
                            bottom = bottomBarHeight + 24.dp,
                        )
                    }
                }.size(
                    if (isExpanded) {
                        56.dp
                    } else {
                        40.dp
                    },
                ),
    ) {
        Icon(
            imageVector = FontAwesomeIcons.Solid.Pen,
            contentDescription = stringResource(id = R.string.compose_title),
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.BottomBar(
    state: BottomBarState,
    provider: NavigationSuiteItemProvider,
    animatedVisibilityScope: AnimatedVisibilityScope,
    showBottomBarLabels: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerShape =
        remember(state) {
            when (state) {
                BottomBarState.FloatingNormal -> RoundedCornerShape(50)
                BottomBarState.FloatingMinimized -> RoundedCornerShape(50)
                BottomBarState.FloatingHidden -> RoundedCornerShape(50)
                BottomBarState.ClassicNormal -> RoundedCornerShape(0)
                BottomBarState.ClassicHidden -> RoundedCornerShape(0)
            }
        }
    val isFloating =
        remember(state) {
            when (state) {
                BottomBarState.FloatingNormal -> true
                BottomBarState.FloatingMinimized -> true
                BottomBarState.FloatingHidden -> true
                BottomBarState.ClassicNormal -> false
                BottomBarState.ClassicHidden -> false
            }
        }
    val isExpanded =
        remember(state) {
            when (state) {
                BottomBarState.FloatingNormal -> true
                BottomBarState.FloatingMinimized -> false
                BottomBarState.FloatingHidden -> true
                BottomBarState.ClassicNormal -> true
                BottomBarState.ClassicHidden -> true
            }
        }

    Glassify(
        shape = containerShape,
        shadowElevation = 8.dp,
        tonalElevation = 8.dp,
        modifier =
            modifier
                .sharedElement(
                    rememberSharedContentState("bottom_surface"),
                    animatedVisibilityScope = animatedVisibilityScope,
                ).let {
                    if (isFloating) {
                        it
                            .padding(
                                horizontal = 16.dp,
                                vertical = 8.dp,
                            ).windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            )
                    } else {
                        it
                    }
                },
    ) {
        Row(
            modifier =
                Modifier
                    .let {
                        if (isFloating) {
                            it
                        } else {
                            it.windowInsetsPadding(
                                WindowInsets.systemBars.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            )
                        }
                    }.padding(
                        horizontal = 12.dp,
                        vertical = 4.dp,
                    ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            provider.itemList.forEachIndexed { index, it ->
                require(it is NavigationSuiteItem.DefaultItem) {
                    "Only default items are supported in the bottom bar. Found: ${it::class.simpleName}"
                }
                if (isExpanded || it.selected) {
                    ShortNavigationBarItem(
                        modifier =
                            it.modifier
                                .sharedElement(
                                    rememberSharedContentState("item_$index"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                ).let {
                                    if (isFloating) {
                                        it
                                    } else {
                                        it.weight(1f)
                                    }
                                },
                        selected = it.selected,
                        onClick = it.onClick,
                        icon = {
                            Box(
                                modifier =
                                    Modifier
                                        .sharedElement(
                                            rememberSharedContentState(
                                                "item_icon_$index",
                                            ),
                                            animatedVisibilityScope = animatedVisibilityScope,
                                        ),
                            ) {
                                NavigationItemIcon(
                                    badge = it.badge,
                                    icon = it.icon,
                                )
                            }
                        },
                        enabled = it.enabled,
                        label = if (isExpanded && showBottomBarLabels) it.label else null,
                        interactionSource = it.interactionSource,
                    )
                }
            }
        }
    }
}

private interface NavigationSuiteItemProvider {
    val itemsCount: Int
    val itemList: MutableObjectList<NavigationSuiteItem>
}

private data class SegmentedGroupPosition(
    val index: Int,
    val size: Int,
)

private fun NavigationSuiteItemProvider.segmentedGroupPosition(
    itemIndex: Int,
    isExpanded: (Int) -> Boolean,
): SegmentedGroupPosition {
    val item = itemList[itemIndex]
    val isExpandable = item is NavigationSuiteItem.ExpandableItem

    var groupStart = itemIndex
    while (groupStart > 0) {
        if (isExpandable && isExpanded(groupStart)) {
            break
        }
        val previousIsExpandable = itemList[groupStart - 1] is NavigationSuiteItem.ExpandableItem
        if (previousIsExpandable != isExpandable) {
            break
        }
        if (isExpandable && isExpanded(groupStart - 1)) {
            break
        }
        groupStart--
    }

    var groupEnd = itemIndex
    while (groupEnd < itemList.size - 1) {
        val nextIsExpandable = itemList[groupEnd + 1] is NavigationSuiteItem.ExpandableItem
        if (nextIsExpandable != isExpandable) {
            break
        }
        if (isExpandable && isExpanded(groupEnd + 1)) {
            break
        }
        if (isExpandable && isExpanded(groupEnd)) {
            break
        }
        groupEnd++
    }

    return SegmentedGroupPosition(
        index = itemIndex - groupStart,
        size = groupEnd - groupStart + 1,
    )
}

@Composable
private fun NavigationSuiteItemGroup(
    provider: NavigationSuiteItemProvider,
    layoutType: NavigationSuiteType,
    actualLayoutType: NavigationSuiteType,
) {
    val expandedStates = remember { mutableStateMapOf<Int, Boolean>() }
    DisposableEffect(provider.itemsCount) {
        expandedStates.keys.removeAll { it >= provider.itemsCount }
        onDispose {}
    }
    if (layoutType == NavigationSuiteType.NavigationBar) {
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            provider.itemList.forEachIndexed { index, item ->
                val groupPosition =
                    provider.segmentedGroupPosition(index) { expandedIndex ->
                        expandedStates[expandedIndex] == true
                    }
                NavigationSuiteSegmentedItem(
                    item = item,
                    index = groupPosition.index,
                    itemsCount = groupPosition.size,
                    expanded = expandedStates[index] == true,
                    onExpandedChange = { expandedStates[index] = it },
                )
            }
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            provider.itemList.forEachIndexed { index, item ->
                when (item) {
                    is NavigationSuiteItem.DefaultItem -> {
                        NavigationSuiteAdaptiveDefaultItem(
                            item = item,
                            actualLayoutType = actualLayoutType,
                            modifier =
                                Modifier.padding(
                                    vertical = 4.dp,
                                ),
                        )
                    }

                    is NavigationSuiteItem.ExpandableItem -> {
                        val groupPosition =
                            provider.segmentedGroupPosition(index) { expandedIndex ->
                                expandedStates[expandedIndex] == true
                            }
                        NavigationSuiteSegmentedItem(
                            item = item,
                            index = groupPosition.index,
                            itemsCount = groupPosition.size,
                            expanded = expandedStates[index] == true,
                            onExpandedChange = { expandedStates[index] = it },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.NavigationSuiteSegmentedItem(
    item: NavigationSuiteItem,
    index: Int,
    itemsCount: Int,
    expanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    when (item) {
        is NavigationSuiteItem.DefaultItem -> {
            NavigationSuiteSegmentedDefaultItem(
                item = item,
                index = index,
                itemsCount = itemsCount,
            )
        }

        is NavigationSuiteItem.ExpandableItem -> {
            NavigationSuiteSegmentedExpandableItem(
                item = item,
                index = index,
                itemsCount = itemsCount,
                expanded = expanded,
                onExpandedChange = onExpandedChange,
            )
        }
    }
}

@Composable
private fun NavigationSuiteSegmentedDefaultItem(
    item: NavigationSuiteItem.DefaultItem,
    index: Int,
    itemsCount: Int,
    contentPadding: PaddingValues = ListItemDefaults.ContentPadding,
) {
    SegmentedListItem(
        content = {
            item.label?.invoke()
        },
        onClick = item.onClick,
        shapes =
            ListItemDefaults.segmentedShapes2(
                index,
                itemsCount,
            ),
        // 条目背景半透明：在凝光毛玻璃底上透出背景。
        colors =
            ListItemDefaults.segmentedColors(
                // 未选中条目同样保持半透明，让毛玻璃底透出来。
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.28f),
                selectedContainerColor =
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
            ),
        leadingContent = item.icon,
        trailingContent = item.badge,
        modifier =
            item.modifier
                .padding(horizontal = 16.dp),
        contentPadding = contentPadding,
    )
}

@Composable
private fun ColumnScope.NavigationSuiteSegmentedExpandableItem(
    item: NavigationSuiteItem.ExpandableItem,
    index: Int,
    itemsCount: Int,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    SegmentedListItem(
        checked = expanded,
        onCheckedChange = onExpandedChange,
        shapes =
            ListItemDefaults.segmentedShapes2(
                index,
                itemsCount,
            ),
        // 条目背景半透明：在凝光毛玻璃底上透出背景。
        colors =
            ListItemDefaults.segmentedColors(
                // 未选中条目同样保持半透明，让毛玻璃底透出来。
                containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.28f),
                selectedContainerColor =
                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
            ),
        content = {
            item.label?.invoke()
        },
        leadingContent = item.icon,
        trailingContent = {
            if (item.children.isNotEmpty()) {
                // COUI 菱形 ↕ 选择箭头：展开/收起指示统一。
                FAIcon(
                    imageVector = CouiSelectArrowIcon,
                    contentDescription =
                        stringResource(
                            if (expanded) R.string.expanded else R.string.collapsed,
                        ),
                )
            }
        },
        modifier =
            item.modifier
                .padding(horizontal = 16.dp),
    )
    AnimatedVisibility(expanded) {
        Column(
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            item.children.forEachIndexed { subIndex, subItem ->
                require(subItem is NavigationSuiteItem.DefaultItem) {
                    "Only default items are supported as expandable children. Found: ${subItem::class.simpleName}"
                }
                NavigationSuiteSegmentedDefaultItem(
                    item = subItem,
                    index = subIndex,
                    itemsCount = item.children.size,
                    contentPadding =
                        ListItemDefaults.ContentPadding
                            .plus(PaddingValues(start = 16.dp)),
                )
            }
        }
    }
}

@Composable
private fun NavigationSuiteAdaptiveDefaultItem(
    item: NavigationSuiteItem.DefaultItem,
    actualLayoutType: NavigationSuiteType,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem(
        modifier = item.modifier.then(modifier),
        selected = item.selected,
        onClick = item.onClick,
        icon = item.icon,
        enabled = item.enabled,
        label = item.label,
        interactionSource = item.interactionSource,
        navigationSuiteType = actualLayoutType,
        badge = item.badge,
    )
}

private sealed interface NavigationSuiteItem {
    data class DefaultItem(
        val selected: Boolean,
        val onClick: () -> Unit,
        val icon: @Composable () -> Unit,
        val modifier: Modifier,
        val enabled: Boolean,
        val label: @Composable (() -> Unit)?,
        val alwaysShowLabel: Boolean,
        val badge: (@Composable () -> Unit)?,
        val colors: NavigationSuiteItemColors?,
        val interactionSource: MutableInteractionSource?,
        val onLongClick: (() -> Unit)? = null,
        val couiIcon: ImageVector? = null,
        val couiTitle: String? = null,
        val couiTitleRes: Int? = null,
    ) : NavigationSuiteItem

    data class ExpandableItem(
        val icon: @Composable () -> Unit,
        val modifier: Modifier,
        val enabled: Boolean,
        val label: @Composable (() -> Unit)?,
        val alwaysShowLabel: Boolean,
        val colors: NavigationSuiteItemColors?,
        val children: MutableObjectList<NavigationSuiteItem>,
    ) : NavigationSuiteItem
}

/** The scope associated with the [NavigationSuiteScope]. */
@ExperimentalMaterial3AdaptiveNavigationSuiteApi
interface NavigationSuiteScope2 {
    /**
     * This function sets the parameters of the default Material navigation item to be used with the
     * Navigation Suite Scaffold. The item is called in [NavigationSuite], according to the
     * current [NavigationSuiteType].
     *
     * For specifics about each item component, see [NavigationBarItem], [NavigationRailItem], and
     * [NavigationDrawerItem].
     *
     * @param selected whether this item is selected
     * @param onClick called when this item is clicked
     * @param icon icon for this item, typically an [Icon]
     * @param modifier the [Modifier] to be applied to this item
     * @param enabled controls the enabled state of this item. When `false`, this component will not
     * respond to user input, and it will appear visually disabled and disabled to accessibility
     * services. Note: as of now, for [NavigationDrawerItem], this is always `true`.
     * @param label the text label for this item
     * @param alwaysShowLabel whether to always show the label for this item. If `false`, the label will
     * only be shown when this item is selected. Note: for [NavigationDrawerItem] this is always `true`
     * @param badge optional badge to show on this item
     * @param colors [NavigationSuiteItemColors] that will be used to resolve the colors used for this
     * item in different states.
     * @param interactionSource an optional hoisted [MutableInteractionSource] for observing and
     * emitting [Interaction]s for this item. You can use this to change the item's appearance
     * or preview the item in different states. Note that if `null` is provided, interactions will
     * still happen internally.
     */
    fun item(
        selected: Boolean,
        onClick: () -> Unit,
        icon: @Composable () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        label: @Composable (() -> Unit)? = null,
        alwaysShowLabel: Boolean = true,
        badge: (@Composable () -> Unit)? = null,
        colors: NavigationSuiteItemColors? = null,
        interactionSource: MutableInteractionSource? = null,
        onLongClick: (() -> Unit)? = null,
        couiIcon: ImageVector? = null,
        couiTitle: String? = null,
        couiTitleRes: Int? = null,
    )

    fun expandableItem(
        icon: @Composable () -> Unit,
        modifier: Modifier = Modifier,
        enabled: Boolean = true,
        label: @Composable (() -> Unit)? = null,
        alwaysShowLabel: Boolean = true,
        colors: NavigationSuiteItemColors? = null,
        children: NavigationSuiteScope2.() -> Unit,
    )
}

@OptIn(ExperimentalMaterial3AdaptiveNavigationSuiteApi::class)
private class NavigationSuiteScopeImpl :
    NavigationSuiteScope2,
    NavigationSuiteItemProvider {
    override fun item(
        selected: Boolean,
        onClick: () -> Unit,
        icon: @Composable () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        label: @Composable (() -> Unit)?,
        alwaysShowLabel: Boolean,
        badge: (@Composable () -> Unit)?,
        colors: NavigationSuiteItemColors?,
        interactionSource: MutableInteractionSource?,
        onLongClick: (() -> Unit)?,
        couiIcon: ImageVector?,
        couiTitle: String?,
        couiTitleRes: Int?,
    ) {
        itemList.add(
            NavigationSuiteItem.DefaultItem(
                selected = selected,
                onClick = onClick,
                icon = icon,
                modifier = modifier,
                enabled = enabled,
                label = label,
                alwaysShowLabel = alwaysShowLabel,
                badge = badge,
                colors = colors,
                interactionSource = interactionSource,
                onLongClick = onLongClick,
                couiIcon = couiIcon,
                couiTitle = couiTitle,
                couiTitleRes = couiTitleRes,
            ),
        )
    }

    override fun expandableItem(
        icon: @Composable (() -> Unit),
        modifier: Modifier,
        enabled: Boolean,
        label: @Composable (() -> Unit)?,
        alwaysShowLabel: Boolean,
        colors: NavigationSuiteItemColors?,
        children: NavigationSuiteScope2.() -> Unit,
    ) {
        itemList.add(
            NavigationSuiteItem.ExpandableItem(
                icon = icon,
                modifier = modifier,
                enabled = enabled,
                label = label,
                alwaysShowLabel = alwaysShowLabel,
                colors = colors,
                children =
                    NavigationSuiteScopeImpl()
                        .apply {
                            children.invoke(this)
                        }.itemList,
            ),
        )
    }

    override val itemList: MutableObjectList<NavigationSuiteItem> = mutableObjectListOf()

    override val itemsCount: Int
        get() = itemList.size
}

@OptIn(ExperimentalMaterial3AdaptiveNavigationSuiteApi::class)
@Composable
private fun rememberStateOfItems(content: NavigationSuiteScope2.() -> Unit): State<NavigationSuiteItemProvider> {
    val latestContent = rememberUpdatedState(content)
    return remember {
        derivedStateOf { NavigationSuiteScopeImpl().apply(latestContent.value) }
    }
}

@Composable
private fun NavigationItemIcon(
    icon: @Composable () -> Unit,
    badge: (@Composable () -> Unit)? = null,
) {
    val iconContent = remember(icon) { movableContentOf(icon) }
    if (badge != null) {
        BadgedBox(badge = { badge.invoke() }) {
            iconContent.invoke()
        }
    } else {
        iconContent.invoke()
    }
}

/**
 * 观察 COUI NavigationBar 上「点击已选中 tab」的手势并补触发 reselect。
 *
 * COUI 库的 NavigationBar 在点击已选中项时，couiNavigationReleaseTarget 返回 null，
 * 不会调用 onSelection —— 导致「单击回顶 / 双击刷新」这类 reselect 行为失效。
 * 这里在 [PointerEventPass.Initial] 只观察不消费，按库源码精确还原每个条目的命中区间：
 *
 * 库布局（NavigationBar.kt）：
 *  外层 Box：tappableElement 水平 insets padding + 16dp 四向 padding，contentAlignment=Center；
 *  BoxWithConstraints：widthIn(max = maximumMenuWidth + 136dp).fillMaxWidth()，maximumMenuWidth =
 *  24 + 70n + 8(n-1)；
 *  56dp 高行 fillMaxWidth + SpaceBetween：[左附件 56dp | 菜单(menuWidth=行宽-136dp) | 右附件 56dp]；
 *  菜单内：horizontal 12dp padding + spacedBy(8dp)，n 个条目 weight(1f) 高 48dp（垂直居中）。
 *
 * 命中已选中 tab 区间且判定为 tap 时回调 [onReselect]；库的触摸动效与未选中项导航不受影响。
 * pointerInput 的 key 只用稳定值（itemCount、insetPx），selectedIndex 与回调走 rememberUpdatedState。
 */
@Composable
private fun Modifier.couiReselectObserver(
    itemCount: Int,
    selectedIndex: Int,
    onReselect: () -> Unit,
): Modifier {
    val currentOnReselect by rememberUpdatedState(onReselect)
    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val density = LocalDensity.current
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val horizontalInsetPx =
        with(density) {
            val insets = WindowInsets.tappableElement.only(WindowInsetsSides.Horizontal)
            insets.getLeft(density, layoutDirection) + insets.getRight(density, layoutDirection)
        }
    val leftInsetPx = with(density) {
        WindowInsets.tappableElement.getLeft(density, layoutDirection)
    }
    return pointerInput(itemCount, horizontalInsetPx) {
        if (itemCount <= 0) return@pointerInput
        fun dp(value: Float) = with(density) { value.dp.toPx() }
        // 库内常量（NavigationBar.kt）：16dp 容器 padding、56dp 行高、56dp 附件、
        // 12dp 菜单内边距、8dp 条目间距、70dp 单条目基准宽、24dp 首尾余量、136dp 附件合计偏移。
        val dp16 = dp(16f)
        val dp56 = dp(56f)
        val dp12 = dp(12f)
        val dp8 = dp(8f)
        val dp70 = dp(70f)
        val dp24 = dp(24f)
        val dp136 = dp(136f)
        val dp4 = dp(4f)
        val itemTop = dp16 + dp4
        val itemBottom = dp16 + dp(52f)
        awaitPointerEventScope {
            var activeId: androidx.compose.ui.input.pointer.PointerId? = null
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (activeId != null) continue
                val down =
                    event.changes.firstOrNull { it.pressed && !it.previousPressed } ?: continue
                val startY = down.position.y
                if (startY < itemTop || startY > itemBottom) continue
                activeId = down.id
                val startX = down.position.x
                var moved = false
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    val change = e.changes.firstOrNull { it.id == activeId } ?: break
                    val dx = change.position.x - startX
                    val dy = change.position.y - startY
                    if (dx * dx + dy * dy > 48f * 48f) moved = true
                    if (!change.pressed) {
                        if (!moved) {
                            // 精确还原库内条目几何。
                            val containerWidth = size.width.toFloat()
                            val available = containerWidth - 2f * dp16 - horizontalInsetPx
                            val capWidth = dp24 + dp70 * itemCount + dp8 * (itemCount - 1)
                            val boxWidth = minOf(available, capWidth + dp136)
                            val menuWidth = boxWidth - dp136
                            val rowStart = leftInsetPx + dp16 + (available - boxWidth) / 2f
                            val itemsStart = rowStart + dp56 + dp12
                            val itemWidth = (menuWidth - 2f * dp12 - dp8 * (itemCount - 1)) / itemCount
                            val x = change.position.x
                            val y = change.position.y
                            if (itemWidth > 0f && y >= itemTop && y < itemBottom) {
                                val idx =
                                    ((x - itemsStart) / (itemWidth + dp8)).toInt()
                                        .coerceIn(0, itemCount - 1)
                                val itemLeft = itemsStart + idx * (itemWidth + dp8)
                                // Rect.contains 语义：left <= x < right。
                                val withinItem = x >= itemLeft && x < itemLeft + itemWidth
                                if (withinItem && idx == currentSelectedIndex) {
                                    currentOnReselect()
                                }
                            }
                        }
                        break
                    }
                }
                activeId = null
            }
        }
    }
}
