package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.itos.coui.chip.CouiChipTabItem
import com.itos.coui.chip.ChipTabRow

/**
 * COUI ChipTab（胶囊分类）栏：API 34+ 且可用背景采样源时使用 COUI ChipTabRow，
 * 选中项呈现凝光胶囊；其余场景回退到 Material FilterChip 行。
 *
 * @param items key 与文案对；key 在栏内必须唯一且在重组期间稳定。
 * @param selectedKey 当前选中的 key。
 * @param onSelectedKeyChange 选中回调（回传 key）。
 */
@Composable
fun CouiChipTabRow(
    items: List<Pair<Any, String>>,
    selectedKey: Any?,
    onSelectedKeyChange: (Any) -> Unit,
    modifier: Modifier = Modifier,
    // 自建采样源需要铺一层底色，否则会和宿主（底部面板/抽屉）的容器色对不上，
    // 在 ChipTab 背后露出一条色差带。默认跟随页面背景，面板内请传入面板容器色。
    backgroundColor: Color = MaterialTheme.colorScheme.background,
) {
    if (items.isEmpty()) return
    val backdrop = LocalFlareCouiBackdrop.current
    val inSampledBody = LocalFlareCouiBackdropSampledBody.current
    // 第 2 项：底部面板/抽屉等宿主没有窗口采样源（backdrop == null）时，
    // 之前会整体退化成 Material FilterChip（截图里的「默认 / 列表」）。
    // 现在与 CouiTabRow 一致，用 SafeCouiChildSurface 自建兄弟采样源，
    // 任何宿主都能渲染 COUI 凝光 ChipTab。
    val useCoui =
        CouiRuntime.enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    if (!useCoui) {
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.forEach { (key, label) ->
                FilterChip(
                    selected = key == selectedKey,
                    onClick = { onSelectedKeyChange(key) },
                    label = { Text(label) },
                )
            }
        }
        return
    }
    // COUI ChipTabRow 对 selectedKey 有 require 断言（选中项必须属于列表），
    // 选中态尚未同步/不在支持列表时回退到首项，避免崩溃。
    val effectiveSelectedKey =
        if (selectedKey != null && items.any { it.first == selectedKey }) {
            selectedKey
        } else {
            items.first().first
        }
    // COUI 要求「每个 chip 一个独立浮动渲染器」（renderers.size 必须与 items.size 一致），
    // 数量不匹配会直接触发库内 require 崩溃——这正是通知页/评论区闪退的成因。
    val renderers =
        androidx.compose.runtime.remember(items.size) {
            List(items.size) { com.itos.coui.effect.CouiFloatingRenderer.standalone() }
        }
    val chipItems = items.map { (key, label) -> CouiChipTabItem(key = key, label = label) }

    @Composable
    fun emit(bd: com.itos.coui.backdrop.CouiBackdrop, m: Modifier) {
        ChipTabRow(
            modifier = m.fillMaxWidth(),
            items = chipItems,
            selectedKey = effectiveSelectedKey,
            onSelectedKeyChange = onSelectedKeyChange,
            backdrop = bd,
            renderers = renderers,
        )
    }

    if (inSampledBody || backdrop == null) {
        // 正文采样节点内（通知 compat 分支 / 评论区筛选栏）：ChipTab 的 floating surface
        // 若采样包含自身的正文 backdrop，会在 layer 录制期间 drawLayer 同一 layer →
        // native 递归栈溢出。改用独立的兄弟采样源，保留完整 COUI 凝光，不降级。
        SafeCouiChildSurface(modifier, backgroundColor = backgroundColor) { safeBackdrop ->
            emit(safeBackdrop, Modifier)
        }
    } else {
        emit(backdrop, modifier)
    }
}
