package dev.dimension.flare.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.ProvideCouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop

/**
 * <a href="https://material.io/design/layout/understanding-layout.html" class="external" target="_blank">Material Design layout</a>.
 *
 * Scaffold implements the basic material design visual layout structure.
 *
 * This component provides API to put together several material components to construct your
 * screen, by ensuring proper layout strategy for them and collecting necessary data so these
 * components will work together correctly.
 *
 * Simple example of a Scaffold with [SmallTopAppBar], [FloatingActionButton]:
 *
 * @sample androidx.compose.material3.samples.SimpleScaffoldWithTopBar
 *
 * To show a [Snackbar], use [SnackbarHostState.showSnackbar].
 *
 * @sample androidx.compose.material3.samples.ScaffoldWithSimpleSnackbar
 *
 * @param modifier the [Modifier] to be applied to this scaffold
 * @param topBar top app bar of the screen, typically a [SmallTopAppBar]
 * @param bottomBar bottom bar of the screen, typically a [NavigationBar]
 * @param snackbarHost component to host [Snackbar]s that are pushed to be shown via
 * [SnackbarHostState.showSnackbar], typically a [SnackbarHost]
 * @param floatingActionButton Main action button of the screen, typically a [FloatingActionButton]
 * @param floatingActionButtonPosition position of the FAB on the screen. See [FabPosition].
 * @param containerColor the color used for the background of this scaffold. Use [Color.Transparent]
 * to have no color.
 * @param contentColor the preferred color for content inside this scaffold. Defaults to either the
 * matching content color for [containerColor], or to the current [LocalContentColor] if
 * [containerColor] is not a color from the theme.
 * @param contentWindowInsets window insets to be passed to [content] slot via [PaddingValues]
 * params. Scaffold will take the insets into account from the top/bottom only if the [topBar]/
 * [bottomBar] are not present, as the scaffold expect [topBar]/[bottomBar] to handle insets
 * instead. Any insets consumed by other insets padding modifiers or [consumeWindowInsets] on a
 * parent layout will be excluded from [contentWindowInsets].
 * @param content content of the screen. The lambda receives a [PaddingValues] that should be
 * applied to the content root via [Modifier.padding] and [Modifier.consumeWindowInsets] to
 * properly offset top and bottom bars. If using [Modifier.verticalScroll], apply this modifier to
 * the child of the scroll, and not on the scroll itself.
 */
/**
 * 供页面顶栏读取的 COUI 背景采样源。仅在 FlareScaffold 的 topBar 槽位内提供，
 * 顶栏据此启用 COUI 渐进模糊；脱离该作用域时顶栏回退到 Material 外观，避免空采样源崩溃。
 */
val LocalFlareCouiBackdrop =
    androidx.compose.runtime.staticCompositionLocalOf<CouiBackdrop?> { null }

/**
 * 标记当前处于「正文采样节点（Modifier.couiBackdrop）内部」。
 * 采样节点内的 COUI floating surface（如 SegmentedControl/ChipTabRow）若直接采样
 * 包含自身的正文 backdrop，会在 layer 录制期间 drawLayer 同一 layer → native 递归栈溢出。
 * 相关组件据此改用独立的兄弟采样源（SafeCouiChildSurface），保留完整 COUI 凝光，
 * 而不是降级为非模糊模式。
 */
val LocalFlareCouiBackdropSampledBody =
    androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
fun FlareScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets.add(WindowInsets(bottom = LocalBottomBarHeight.current)),
    content: @Composable (PaddingValues) -> Unit,
) {
    // COUI 凝光/渐变模糊采样源：正文作为不透明取景节点，顶栏作为兄弟节点在其上方模糊取景。
    // 仅 API 34+ 存在凝光消费方，低版本跳过采样层录制以避免无谓的每帧离屏开销。
    // 安全模式（上次启动崩溃）下完全不创建采样源：所有 COUI 消费方自动回退 Material。
    val couiBackdrop = if (CouiRuntime.enabled) rememberCouiBackdrop() else null
    val couiEnabled =
        CouiRuntime.enabled &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    // COUI 大标题顶栏（库 LargeTopAppBar）的折叠连接由顶栏注册到 FlareCouiAppBarScroll，
    // 这里挂到 Scaffold 根部——顶栏与正文是兄弟节点，连接必须挂在两者的共同祖先上才能收到正文滚动。
    val couiAppBarConnection = FlareCouiAppBarScroll.connection
    Scaffold(
        modifier =
            modifier.then(
                if (couiEnabled && couiAppBarConnection != null) {
                    Modifier.nestedScroll(couiAppBarConnection)
                } else {
                    Modifier
                },
            ),
        topBar = {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalFlareCouiBackdrop provides couiBackdrop,
            ) {
                if (couiEnabled && couiBackdrop != null) {
                    // 顶栏作用域同时提供菜单采样源（采样节点为正文 Box，不含顶栏自身，无自采样）。
                    com.itos.coui.menu.ProvideCouiMenuBackdrop(backdrop = couiBackdrop) {
                        ProvideCouiBackdrop(backdrop = couiBackdrop) { topBar() }
                    }
                } else {
                    topBar()
                }
            }
        },
        bottomBar = bottomBar,
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton,
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
    ) { padding ->
        val body: @androidx.compose.runtime.Composable () -> Unit = {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalFlareCouiBackdrop provides couiBackdrop,
                dev.dimension.flare.ui.component.LocalFlareBackdrop provides couiBackdrop,
                LocalFlareCouiBackdropSampledBody provides true,
            ) {
                if (couiEnabled && couiBackdrop != null) {
                    ProvideCouiBackdrop(backdrop = couiBackdrop) {
                        // 正文挂采样节点（官方 DemoBlurTutorial 的标准用法）：
                        // 顶栏/底栏/菜单/搜索框的凝光模糊都从这里取景。
                        // 此前的「页面无法滚动」根因是 COUI 顶栏未参与折叠导致嵌套滚动吞掉全部增量，
                        // 与采样节点无关（已在 FlareTopAppBar 中修复）。
                        //
                        // 「滚动后顶栏模糊失效」修复（第 6 项）：COUI 约定采样源必须是不透明
                        // 节点。Scaffold 的 containerColor 画在采样节点之外，滚动过 header 后
                        // 列表间隙/contentPadding 区域采样为透明，顶栏渐变模糊随之失去内容。
                        // 给采样节点补页面底色，保证任意滚动位置都有不透明内容可模糊。
                        androidx.compose.foundation.layout.Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    // 顺序关键：底色必须在 couiBackdrop 之内（之后），
                                    // 否则不进采样源——列表滚动到间隙/contentPadding 区域时
                                    // 采样层为透明，顶栏渐变模糊随之「偶发失效」（第 4 项根因）。
                                    .couiBackdrop(couiBackdrop)
                                    .background(containerColor),
                        ) {
                            content(padding)
                        }
                    }
                } else {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        content(padding)
                    }
                }
            }
        }
        if (couiEnabled && couiBackdrop != null) {
            // 正文作用域同时暴露采样源：菜单/弹窗/ChipTab 等正文内消费方据此启用背景模糊。
            com.itos.coui.menu.ProvideCouiMenuBackdrop(backdrop = couiBackdrop) { body() }
        } else {
            body()
        }
    }
}
