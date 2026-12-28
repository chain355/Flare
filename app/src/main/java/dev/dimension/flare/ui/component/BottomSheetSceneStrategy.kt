package dev.dimension.flare.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import dev.dimension.flare.ui.component.platform.LocalWindowSizeClass
import dev.dimension.flare.ui.component.platform.WindowSizeClass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val LocalBottomSheetExpandRequest: ProvidableCompositionLocal<() -> Unit> =
    compositionLocalOf { {} }

@OptIn(ExperimentalMaterial3Api::class)
private class BottomSheetScene<T : Any>(
    override val key: Any,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val properties: BottomSheetProperties,
    private val entry: NavEntry<T>,
    private val onBack: () -> Unit,
) : OverlayScene<T> {
    override val entries: List<NavEntry<T>> = listOf(entry)
    lateinit var sheetState: SheetState
    private val couiVisible = androidx.compose.runtime.mutableStateOf(false)
    private var useCoui = false
    /** 拖拽/点外部关闭时已先播过退场动画，onRemove 不必再等，避免双重延迟。 */
    private var dismissAnimated = false

    override val content: @Composable (() -> Unit) = {
        val couiBackdrop =
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                com.itos.coui.menu.rememberCouiWindowBackdrop()
            } else {
                null
            }
        val couiAvailable =
            dev.dimension.flare.ui.component.CouiRuntime.enabled && couiBackdrop != null
        if (couiAvailable) {
            useCoui = true
            // COUI 半屏 sheet：凝光材质 + 半屏高度 + 拖拽关闭。
            // scrollableContent=true 让库内有界测量滚动内容（此前「无限高度」崩溃的修复开关）。
            // 退场期间（dismissAnimated=true）不再回写 visible=true：否则面板内容的频繁
            // 重组（撰写/分享面板状态变化）会把 visible 拉回 true，取消库退场动画，
            // 表现为「点外关闭瞬间消失无退场动画」。
            if (!dismissAnimated) {
                couiVisible.value = true
            }
            var pendingDismiss by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            com.itos.coui.sheet.BottomSheet(
                visible = couiVisible,
                onDismissRequest = {
                    if (!dismissAnimated) {
                        dismissAnimated = true
                        couiVisible.value = false
                        pendingDismiss = true
                    }
                },
                dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                backdrop = couiBackdrop,
                nestedScrollEnabled = true,
                scrollableContent = true,
                draggable = true,
                dismissOnClickOutside = properties.couiDismissOnClickOutside,
            ) {
                // 关键修复：scrollableContent 模式下库内会用无界高度测量内容，
                // 内容里自带的可滚动组件（分享面板/撰写页等）会被测出无限最大高度直接崩溃
                // （crash-20261201-141307: Vertically scrollable component ... infinity maximum height）。
                // heightIn(max) 提供有界上界：矮内容按自然高度展开，高内容限高滚动；
                // fullScreen（分享面板）时上界抬到整屏，呈现 COUI 全屏 sheet。
                val screenHeightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                val maxHeightDp = if (properties.fullScreen) screenHeightDp.toFloat() else screenHeightDp * 0.72f
                androidx.compose.foundation.layout.Box(
                    modifier =
                        androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxHeightDp.dp),
                ) {
                    // 窗口外正文保持旧版「清晰 + 压暗」；面板自身为 COUI 半透明玻璃材质，
                    // 不做系统级跨窗口背景模糊（用户确认窗口外不要模糊）。
                    // 向 sheet 内的页面提供窗口级采样源：撰写页/分享面板的顶栏按钮
                    // （CouiIconButton）与凝光胶囊据此进入 COUI 材质分支，呈现与设置页
                    // 顶栏同款的凝光视效；此前未提供导致这些按钮一律回退 Material。
                    androidx.compose.runtime.CompositionLocalProvider(
                        dev.dimension.flare.ui.component.LocalFlareCouiBackdrop provides couiBackdrop,
                    ) {
                        entry.Content()
                    }
                }
            }
            // 等待 COUI 退场动画结束后再通知宿主移除组合节点，避免面板瞬间消失。
            androidx.compose.runtime.LaunchedEffect(pendingDismiss) {
                if (pendingDismiss) {
                    delay(420)
                    onBack()
                }
            }
        } else {
            val useDialog =
                properties.adaptiveDialog && LocalWindowSizeClass.current != WindowSizeClass.Compact
            if (useDialog) {
                Dialog(
                    onDismissRequest = { onBack() },
                    properties = properties.dialogProperties,
                ) {
                    Box(modifier = Modifier.padding(24.dp).imePadding()) {
                        CompositionLocalProvider(LocalBottomSheetExpandRequest provides {}) {
                            entry.Content()
                        }
                    }
                }
            } else {
                val scope = rememberCoroutineScope()
                sheetState =
                    rememberBottomSheetState(
                        initialValue =
                            if (properties.expandFully) SheetValue.Expanded else SheetValue.PartiallyExpanded,
                    enabledValues =
                        if (properties.expandFully) {
                            setOf(SheetValue.Hidden, SheetValue.Expanded)
                        } else {
                            setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
                        },
                )
            ModalBottomSheet(
                onDismissRequest = { onBack() },
                properties = properties.properties,
                sheetState = sheetState,
                contentWindowInsets = {
                    if (properties.adaptiveDialog) {
                        BottomSheetDefaults.modalWindowInsets.only(WindowInsetsSides.Top)
                    } else {
                        BottomSheetDefaults.modalWindowInsets
                    }
                },
            ) {
                CompositionLocalProvider(
                    LocalBottomSheetExpandRequest provides {
                        scope.launch { sheetState.expand() }
                    },
                ) {
                    entry.Content()
                }
            }
            }
        }
    }

    override suspend fun onRemove() {
        if (useCoui) {
            // 页内返回键 / navigate up 走 navigation pop → scene 被移除 → 调用本方法。
            // 此前只置 visible=false 就返回，组合随即被移除，COUI 退场动画来不及播放
            // （撰写窗口、分享面板点关闭直接消失）。onRemove 为 suspend，navigation3 会
            // 等待其完成，因此先触发 visible=false 播放退场动画，再 delay 等动画播完。
            // 拖拽 / 点外部关闭已走 onDismissRequest 预先播过动画，用标志避免重复等待。
            if (!dismissAnimated) {
                dismissAnimated = true
                couiVisible.value = false
                delay(420)
            }
        } else if (::sheetState.isInitialized) {
            sheetState.hide()
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as BottomSheetScene<*>

        // Compare by contentKey values rather than NavEntry object identity (content ===).
        // NavEntry wrappers are recreated with new closure instances on every recomposition
        // (the lambda is passed to a constructor, not a @Composable function, so it is never
        // a stable ComposableLambda). Using object identity would cause false inequality,
        // causing LaunchedEffect(overlayScenes) to add a new scene on every recomposition
        // while the old one is still animating → duplicate ModalBottomSheet dialogs sharing
        // the same SaveableStateProvider key → crash.
        return key == other.key &&
            previousEntries.map { it.contentKey } == other.previousEntries.map { it.contentKey } &&
            overlaidEntries.map { it.contentKey } == other.overlaidEntries.map { it.contentKey } &&
            entry.contentKey == other.entry.contentKey
    }

    override fun hashCode(): Int =
        key.hashCode() * 31 +
            previousEntries.map { it.contentKey }.hashCode() * 31 +
            overlaidEntries.map { it.contentKey }.hashCode() * 31 +
            entry.contentKey.hashCode()
}

@OptIn(ExperimentalMaterial3Api::class)
internal class BottomSheetSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val lastEntry = entries.lastOrNull()
        val properties = lastEntry?.metadata?.get(BOTTOMSHEET_KEY) as? BottomSheetProperties
        return properties?.let { properties ->
            BottomSheetScene(
                key = lastEntry.contentKey,
                previousEntries = entries.dropLast(1),
                overlaidEntries = entries.dropLast(1),
                entry = lastEntry,
                properties = properties,
                onBack = onBack,
            )
        }
    }

    companion object {
        private const val BOTTOMSHEET_KEY = "bottom_sheet"

        internal fun isBottomSheetEntry(entry: NavEntry<*>): Boolean = entry.metadata[BOTTOMSHEET_KEY] is BottomSheetProperties

        fun bottomSheet(
            properties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
            expandFully: Boolean = false,
            /** COUI 分支：是否允许点击 sheet 外部关闭（撰写页等需要防误触的页面传 false）。 */
            dismissOnClickOutside: Boolean = true,
            /** COUI 分支：分享面板以整屏高度呈现全屏 sheet。 */
            fullScreen: Boolean = false,
            adaptiveDialog: Boolean = false,
            dialogProperties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
        ): Map<String, Any> =
            mapOf(
                BOTTOMSHEET_KEY to
                    BottomSheetProperties(
                        properties = properties,
                        expandFully = expandFully,
                        couiDismissOnClickOutside = dismissOnClickOutside,
                        fullScreen = fullScreen,
                        adaptiveDialog = adaptiveDialog,
                        dialogProperties = dialogProperties,
                    ),
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private data class BottomSheetProperties(
    val properties: ModalBottomSheetProperties,
    val expandFully: Boolean,
    val couiDismissOnClickOutside: Boolean = true,
    val fullScreen: Boolean = false,
    val adaptiveDialog: Boolean,
    val dialogProperties: DialogProperties,
)
