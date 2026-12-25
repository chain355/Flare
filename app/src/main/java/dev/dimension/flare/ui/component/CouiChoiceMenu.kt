package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.menu.CouiMenuAnchor
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.rememberCouiMenuAnchor

/**
 * COUI 单选列表菜单（系统「菜单」演示红框样式）：
 * 暗色圆角浮层、条目纯文字、选中项以强调色胶囊高亮。
 *
 * 宿主需在触发元素上挂 [rememberCouiMenuAnchor] 返回的 anchor
 * （`Modifier.couiMenuAnchor(anchor)`），并把 [anchor] 传入本组件，
 * 菜单会锚定到该元素弹出。
 *
 * 无 COUI 菜单采样源（安全模式 / 低版本）时回退到 Material 下拉菜单。
 */
@Composable
public fun <T> CouiChoiceMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<Pair<T, String>>,
    selectedKey: T?,
    onSelect: (T) -> Unit,
    anchor: CouiMenuAnchor? = null,
    modifier: Modifier = Modifier,
    headerText: String? = null,
    offset: DpOffset = DpOffset.Zero,
    /** 非模态菜单（最新内容提示等）可传 focusable=false，让菜单外触摸继续作用于列表。 */
    properties: PopupProperties = PopupProperties(focusable = true),
    /** 条目左侧图标（可选）：返回值非空时展示平台/类型图标。 */
    iconProvider: (T) -> androidx.compose.ui.graphics.vector.ImageVector? = { null },
) {
    // 库 Menu 内部通过 CouiMenuMotion 在 expanded=false 后继续组合以播放退场动画
    // （motion.visible 保持到弹簧收敛才移除 Popup）。此前这里顶层 `if (!expanded) return`
    // 会在动画开始前就把整个库菜单从组合中移除，导致退场动画完全丢失（第 2 项）。
    // rememberCouiWindowBackdrop 是 @Composable 调用，必须无条件先行调用。
    val couiEnabled =
        CouiRuntime.enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            com.itos.coui.menu.rememberCouiWindowBackdrop() != null
    if (!couiEnabled) {
        if (!expanded) return
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
        ) {
            items.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    leadingIcon =
                        iconProvider(value)?.let { icon ->
                            { FAIcon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        },
                    onClick = {
                        onSelect(value)
                        onDismissRequest()
                    },
                    // 选中态用主题色文字标记，不再绘制行尾 ✓。
                    colors =
                        androidx.compose.material3.MenuDefaults.itemColors(
                            textColor =
                                if (value == selectedKey) {
                                    androidx.compose.material3.MaterialTheme.colorScheme.primary
                                } else {
                                    androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                                },
                        ),
                )
            }
        }
        return
    }
    Menu(
        modifier = modifier,
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        items =
            items.map { (value, label) ->
                CouiMenuItem(
                    value = value,
                    text = label,
                    icon = iconProvider(value),
                    selected = value == selectedKey,
                )
            },
        onItemClick = { item ->
            onSelect(item.value)
            // 与 Material 回退分支保持一致：点条目后自动收起菜单。
            onDismissRequest()
        },
        anchor = anchor,
        offset = offset,
        properties = properties,
        headerText = headerText,
    )
}
