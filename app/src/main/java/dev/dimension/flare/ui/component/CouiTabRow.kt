package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.segmentbutton.SegmentedControl

/**
 * 在正文采样节点（`Modifier.couiBackdrop`）内部为 COUI floating surface 建立安全采样源。
 *
 * COUI 库要求 backdrop 的源是「不含本控件的不透明 SDR 兄弟背景节点」。正文采样节点的
 * `drawSource` 是整个正文内容，正文内的 floating surface（分段/ChipTab）若在绘制期间
 * 采样同一个 backdrop，就会在该 layer 正被 `record { drawContent() }` 录制时回调
 * `backdrop.draw` → `drawLayer` 同一个正在录制的 layer → native 递归栈溢出（SIGSEGV，
 * Java 层崩溃处理器完全抓不到，即此前「打开即闪退但日志无堆栈」的根因）。
 *
 * 这里创建一个独立 backdrop，其采样节点只画页面不透明底色且不含消费方本体，与消费方
 * 互为兄弟——保留完整 COUI 凝光材质（模糊 / 轮廓光 / 按压 / 滑动指示），不是降级到
 * Material，也彻底杜绝录制重入。
 */
@Composable
internal fun SafeCouiChildSurface(
    modifier: Modifier = Modifier,
    // 浮层按钮（如「查看最新内容」）需要透明采样源，否则会在按钮背后铺一块
    // 页面底色形成黑色圆罩。
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable (CouiBackdrop) -> Unit,
) {
    val backdrop = rememberCouiBackdrop()
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .couiBackdrop(backdrop)
                .background(backgroundColor),
        )
        content(backdrop)
    }
}

/**
 * COUI 凝光胶囊分类栏：API 34+ 使用 COUI SegmentedControl，
 * 选中项以带凝光按压动效的胶囊滑动指示器呈现，取代 Material 下划线。
 * 低版本回退到带胶囊指示的 Material TabRow。
 *
 * @param labels 分类文案列表
 * @param selectedIndex 当前选中下标
 * @param onSelected 选中回调
 */
@Composable
fun CouiTabRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    backdropOverride: CouiBackdrop? = null,
) {
    if (labels.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    val backdrop = LocalFlareCouiBackdrop.current
    val inSampledBody = LocalFlareCouiBackdropSampledBody.current
    val useCoui =
        CouiRuntime.enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    // 各页面统一：分段选择器不铺满全屏，左右留出与帖子卡片一致的边距。
    val insetModifier = modifier.fillMaxWidth().padding(horizontal = 12.dp)
    if (useCoui) {
        val renderer =
            androidx.compose.runtime.remember {
                com.itos.coui.effect.CouiFloatingRenderer.standalone()
            }
        // 第 6 项：抽屉等独立窗口里 LocalFlareCouiBackdrop 为空，之前会退化成 Material
        // TabRow 导致「tab 栏看不见」；现在统一用 SafeCouiChildSurface 自建采样源，
        // 任何宿主都能渲染 COUI 分段选择器。
        if (backdropOverride != null) {
            SegmentedControl(
                modifier = insetModifier,
                labels = labels,
                selectedIndex = safeIndex,
                onSelected = onSelected,
                backdrop = backdropOverride,
                renderer = renderer,
                small = small,
                themeTint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            )
        } else if (inSampledBody || backdrop == null) {
            // 正文采样节点内：用独立的兄弟采样源，保留完整 COUI 凝光而不递归。
            SafeCouiChildSurface(insetModifier) { safeBackdrop ->
                SegmentedControl(
                    modifier = Modifier.fillMaxWidth(),
                    labels = labels,
                    selectedIndex = safeIndex,
                    onSelected = onSelected,
                    backdrop = safeBackdrop,
                    renderer = renderer,
                    small = small,
                    // 分段选择器的染色跟随系统主题色（monet）。
                    themeTint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            // 顶栏 / 普通页面：正文是兄弟采样源，天然安全。
            SegmentedControl(
                modifier = insetModifier,
                labels = labels,
                selectedIndex = safeIndex,
                onSelected = onSelected,
                backdrop = backdrop,
                renderer = renderer,
                small = small,
                themeTint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            )
        }
    } else {
        androidx.compose.material3.SecondaryTabRow(
            modifier = insetModifier,
            selectedTabIndex = safeIndex,
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            divider = {},
        ) {
            labels.forEachIndexed { index, label ->
                androidx.compose.material3.Tab(
                    selected = index == safeIndex,
                    onClick = { onSelected(index) },
                    text = {
                        androidx.compose.material3.Text(
                            label,
                            maxLines = 1,
                            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                        )
                    },
                )
            }
        }
    }
}
