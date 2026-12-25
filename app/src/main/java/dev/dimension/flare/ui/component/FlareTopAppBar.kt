package dev.dimension.flare.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.topappbar.TopAppBar as CouiTopAppBar

/**
 * COUI 大标题顶栏（库 LargeTopAppBar）与页面正文之间的嵌套滚动桥。
 *
 * 库顶栏的折叠由 [com.itos.coui.topappbar.CouiTopAppBarScrollBehavior.nestedScrollConnection] 驱动，
 * 该连接必须挂在「正文滚动的祖先链」上（顶栏与正文是兄弟节点，挂在顶栏自身上收不到滚动）。
 * 顶栏组件无法直接访问 FlareScaffold 的 modifier，因此顶栏组合时把连接注册到这里，
 * FlareScaffold 读取并挂到 Scaffold 根部。
 */
object FlareCouiAppBarScroll {
    var connection by androidx.compose.runtime.mutableStateOf<androidx.compose.ui.input.nestedscroll.NestedScrollConnection?>(
        null,
    )
        private set

    internal fun attach(connection: androidx.compose.ui.input.nestedscroll.NestedScrollConnection) {
        this.connection = connection
    }

    internal fun detach(connection: androidx.compose.ui.input.nestedscroll.NestedScrollConnection) {
        if (this.connection === connection) {
            this.connection = null
        }
    }
}

@ExperimentalMaterial3Api
@Composable
fun FlareTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            actionIconContentColor = MaterialTheme.colorScheme.primary,
        ),
    scrollBehavior: TopAppBarScrollBehavior? = null,
    /** COUI 分支：true 时不渲染渐进模糊背景（撰写弹窗等 sheet 场景，与下半部材质统一），
     *  按钮凝光作用域保留。 */
    plainSurface: Boolean = false,
) {
    val couiBackdrop = LocalFlareCouiBackdrop.current
    if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
        couiBackdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    ) {
        // 关键修复：COUI 顶栏不参与折叠动画，Material 顶栏不会被组合，
        // scrollBehavior.heightOffsetLimit 会保持默认的 -∞，
        // 其嵌套滚动连接会把页面内容的全部滚动增量吞掉（表现为时间线/设置页无法上下滑动）。
        androidx.compose.runtime.SideEffect {
            scrollBehavior?.state?.heightOffsetLimit = 0f
        }
        if (plainSurface) {
            // sheet 内场景（撰写弹窗等）：不渲染顶栏自身的渐进模糊背景——sheet 表面已是
            // Kawase 模糊材质，两种材质叠加会出现「顶部一条渐变模糊带」。
            //
            // 「按钮透出底下内容」修复（不降级）：此前 TopAppBarSurface(backdrop = 窗口源)
            // 内部的 destination 采样 parent（窗口源）——那是 sheet 底下的主界面内容，
            // 按钮玻璃于是把主界面画面透了出来。改为自建独立采样源 surfaceSource：
            // 源节点只画一层与 sheet 表面色调一致的不透明底色（不含按钮自身），按钮
            // 凝光的模糊底即该底色，与下半部分材质观感统一，采样链全程无自采样递归。
            val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
            val surfaceSource = com.itos.coui.backdrop.rememberCouiBackdrop()
            // 「全透明顶栏 + 凝光按钮共存」修复（1.9.12，不降级）：
            // 采样源底色改为全透明——顶栏区域完全交给 sheet 玻璃材质，不再有任何
            // 叠加色层（1.9.11 的半透明色在部分深浅色组合下仍有轻微割裂感）。采样源
            // 仅是 sheet 内的兄弟节点（不含主界面与按钮自身），按钮凝光在其上叠加
            // 自身玻璃材质，既不透底也无色带。
            val sheetTint = androidx.compose.ui.graphics.Color.Transparent
            androidx.compose.foundation.layout.Box(
                modifier = modifier.fillMaxWidth(),
            ) {
                // 采样源节点：顶栏区域的半透明玻璃底色（兄弟节点，不含顶栏按钮）。
                androidx.compose.foundation.layout.Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .couiBackdrop(surfaceSource)
                            .background(sheetTint),
                )
                com.itos.coui.topappbar.TopAppBarSurface(
                    modifier = Modifier.fillMaxWidth(),
                    backdrop = surfaceSource,
                    backgroundAlpha = 0f,
                    dark = isDark,
                ) {
                    // sheet 内的 COUI backdrop 一并替换为 surfaceSource：
                    // 撰写页内其余凝光消费方同样不应采样窗口源透底。
                    androidx.compose.runtime.CompositionLocalProvider(
                        dev.dimension.flare.ui.component.LocalFlareCouiBackdrop provides surfaceSource,
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    // 撰写弹窗顶栏：左右边距 16dp（与正文内容区对齐，此前 32dp 过宽），
                                    // 高度取 COUI 标准顶栏高度的 1.3 倍——顶栏更宽松，按钮仍居中。
                                    .height(com.itos.coui.topappbar.CouiTopAppBarDefaults.height * 1.3f)
                                    .padding(horizontal = 16.dp),
                            // COUI sheet 面板已含状态栏留白（库 topSpacing），不再叠加状态栏 inset。
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            androidx.compose.runtime.CompositionLocalProvider(
                                LocalFlareCouiToolbarScope provides true,
                                LocalFlareToolbarBackdrop provides surfaceSource,
                            ) {
                                navigationIcon()
                            }
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier.weight(1f),
                            ) {
                                title()
                            }
                            androidx.compose.runtime.CompositionLocalProvider(
                                LocalFlareCouiToolbarScope provides true,
                                LocalFlareToolbarBackdrop provides surfaceSource,
                            ) {
                                actions()
                            }
                        }
                    }
                }
            }
            return
        }
        // COUI 紧凑顶栏：自带渐进模糊背景，actions 内的按钮自动获得顶栏凝光作用域。
        CouiTopAppBar(
            modifier = modifier,
            title = title,
            navigationIcon = {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalFlareCouiToolbarScope provides true,
                    LocalFlareToolbarBackdrop provides couiBackdrop,
                ) {
                    navigationIcon()
                }
            },
            actions = {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalFlareCouiToolbarScope provides true,
                    LocalFlareToolbarBackdrop provides couiBackdrop,
                ) {
                    actions()
                }
            },
            backdrop = couiBackdrop,
            windowInsets = windowInsets,
        )
    } else {
        androidx.compose.material3.TopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            expandedHeight = expandedHeight,
            windowInsets = WindowInsets(),
            colors = colors,
            scrollBehavior = scrollBehavior,
            contentPadding = windowInsets.asPaddingValues(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FlareLargeFlexibleTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: (@Composable () -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    titleHorizontalAlignment: Alignment.Horizontal = Alignment.Start,
    collapsedHeight: Dp = TopAppBarDefaults.LargeAppBarCollapsedHeight,
    expandedHeight: Dp =
        if (subtitle != null) {
            TopAppBarDefaults.LargeFlexibleAppBarWithSubtitleExpandedHeight
        } else {
            TopAppBarDefaults.LargeFlexibleAppBarWithoutSubtitleExpandedHeight
        },
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.background,
            actionIconContentColor = MaterialTheme.colorScheme.primary,
        ),
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val couiBackdrop = LocalFlareCouiBackdrop.current
    if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
        couiBackdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
        subtitle == null
    ) {
        // COUI 原生大标题顶栏：直接复用组件库的 LargeTopAppBar（原版渐变模糊 + 凝光 + 折叠动画），
        // 不再自绘。库的折叠由库自己的 scrollBehavior 驱动，其 nestedScrollConnection 必须挂在
        // 正文滚动的祖先链上——通过 FlareCouiAppBarScroll 注册、由 FlareScaffold 挂到 Scaffold 根部。
        // Material scrollBehavior 保持挂接但 heightOffsetLimit 归零：不再吞滚动、也不再驱动折叠。
        androidx.compose.runtime.SideEffect {
            scrollBehavior?.state?.heightOffsetLimit = 0f
        }
        val couiBehavior = com.itos.coui.topappbar.CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        androidx.compose.runtime.DisposableEffect(couiBehavior) {
            FlareCouiAppBarScroll.attach(couiBehavior.nestedScrollConnection)
            onDispose { FlareCouiAppBarScroll.detach(couiBehavior.nestedScrollConnection) }
        }
        val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
        com.itos.coui.topappbar.LargeTopAppBar(
            title = title,
            navigationIcon = {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalFlareCouiToolbarScope provides true,
                    LocalFlareToolbarBackdrop provides couiBackdrop,
                ) {
                    navigationIcon()
                }
            },
            actions = {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalFlareCouiToolbarScope provides true,
                    LocalFlareToolbarBackdrop provides couiBackdrop,
                ) {
                    actions()
                }
            },
            scrollBehavior = couiBehavior,
            dark = isDark,
            backdrop = couiBackdrop,
        )
    } else if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
        couiBackdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    ) {
        // 带 subtitle 的页面（库 LargeTopAppBar 无 subtitle 槽）：沿用库 TopAppBarSurface 材质的自绘折叠顶栏。
        val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
        val density = androidx.compose.ui.platform.LocalDensity.current
        val collapsedBarHeight = 64.dp
        val extraHeight = (expandedHeight - collapsedBarHeight).coerceAtLeast(0.dp)
        val extraPx = with(density) { extraHeight.toPx() }
        // 与 Material 折叠顶栏共用同一 scrollBehavior：折叠量由嵌套滚动增量驱动。
        androidx.compose.runtime.SideEffect {
            scrollBehavior?.state?.heightOffsetLimit = -extraPx
        }
        val offset = scrollBehavior?.state?.heightOffset ?: 0f
        val progress = if (extraPx <= 0f) 0f else ((-offset) / extraPx).coerceIn(0f, 1f)
        val titleScale = androidx.compose.ui.util.lerp(1f, 0.62f, progress)
        // 状态栏 inset 必须计入顶栏总高度：否则上划折叠到 64dp 时内容会顶进状态栏区域。
        // Material 分支通过 windowInsets 参数由 M3 内部处理，COUI 分支需要自己叠加。
        val statusBarInset = windowInsets.asPaddingValues().calculateTopPadding()
        val barHeight = statusBarInset + collapsedBarHeight + extraHeight * (1f - progress)

        com.itos.coui.topappbar.TopAppBarSurface(
            modifier =
                modifier
                    .fillMaxWidth()
                    .height(barHeight),
            backdrop = couiBackdrop,
            dark = isDark,
            backgroundAlpha = 1f,
        ) {
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth()) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalFlareCouiToolbarScope provides true,
                LocalFlareToolbarBackdrop provides couiBackdrop,
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 12.dp, start = 12.dp),
                ) {
                    navigationIcon()
                }
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 64.dp, end = 64.dp, bottom = 14.dp)
                        .graphicsLayer {
                            scaleX = titleScale
                            scaleY = titleScale
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        },
                ) {
                    androidx.compose.foundation.layout.Column {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.material3.LocalTextStyle provides
                                MaterialTheme.typography.headlineMedium,
                        ) {
                            title()
                        }
                        subtitle?.let {
                            androidx.compose.foundation.layout.Box(
                                Modifier.graphicsLayer {
                                    alpha = (1f - progress * 1.8f).coerceIn(0f, 1f)
                                },
                            ) {
                                it()
                            }
                        }
                    }
                }
                androidx.compose.foundation.layout.Row(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 12.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    actions()
                }
            }
            }
        }
    } else {
        androidx.compose.material3.LargeFlexibleTopAppBar(
            title = title,
            modifier = modifier,
            subtitle = subtitle,
            navigationIcon = navigationIcon,
            actions = actions,
            titleHorizontalAlignment = titleHorizontalAlignment,
            collapsedHeight = collapsedHeight,
            expandedHeight = expandedHeight,
            windowInsets = windowInsets,
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    }
}
