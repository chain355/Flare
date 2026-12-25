package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.menu.CouiMenuAnchor
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.theme.CouiColor

/** [CouiDropdownMenu] 的条目模型（数据驱动，映射为库 [CouiMenuItem]）。 */
data class CouiDropdownItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector? = null,
    /** 选中态（单选列表高亮）。 */
    val selected: Boolean = false,
    /** 勾选标记（null 不显示，true 勾选）。 */
    val checked: Boolean? = null,
    val enabled: Boolean = true,
    /** 危险操作：图标与文字用强调红色（删除 / 举报等）。 */
    val danger: Boolean = false,
    /** 在该条目前渲染分隔线。 */
    val dividerBefore: Boolean = false,
)

/**
 * COUI 原厂下拉菜单（图三样式：暗色玻璃浮层、凝光模糊、按压预选、原厂动效）。
 * 直接封装组件库的 [Menu]，替换自研 [FlareDropdownMenu] / Material ExposedDropdownMenu。
 *
 * 触发元素需挂 [com.itos.coui.menu.rememberCouiMenuAnchor] 返回的 anchor
 * （`Modifier.couiMenuAnchor(anchor)`）并把 [anchor] 传入，菜单锚定该元素弹出。
 */
@Composable
fun <T> CouiDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<CouiDropdownItem<T>>,
    onItemClick: (T) -> Unit,
    anchor: CouiMenuAnchor? = null,
    modifier: Modifier = Modifier,
    properties: PopupProperties = PopupProperties(focusable = true),
) {
    val couiEnabled =
        CouiRuntime.enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            com.itos.coui.menu.rememberCouiWindowBackdrop() != null
    if (!couiEnabled) {
        // 回退：Material 下拉菜单（保持功能可用）。
        if (!expanded) return
        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            properties = properties,
        ) {
            items.forEach { item ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { androidx.compose.material3.Text(item.label) },
                    leadingIcon =
                        item.icon?.let {
                            { FAIcon(it, contentDescription = null) }
                        },
                    // 选中态由主题色文字/原生 Menu 高亮表达，不再绘制行尾勾选 ✓。
                    colors =
                        androidx.compose.material3.MenuDefaults.itemColors(
                            textColor =
                                when {
                                    item.danger -> androidx.compose.material3.MaterialTheme.colorScheme.error
                                    item.selected -> androidx.compose.material3.MaterialTheme.colorScheme.primary
                                    else -> androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                                },
                        ),
                    enabled = item.enabled,
                    onClick = {
                        onDismissRequest()
                        onItemClick(item.value)
                    },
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
            items.map { item ->
                CouiMenuItem(
                    value = item.value,
                    text = item.label,
                    icon = item.icon,
                    selected = item.selected,
                    enabled = item.enabled,
                    checked = item.checked,
                    dividerBefore = item.dividerBefore,
                    iconTint =
                        when {
                            item.danger ->
                                if (com.itos.coui.theme.LocalCouiDarkTheme.current == true) {
                                    CouiColor.Night.RED
                                } else {
                                    CouiColor.Day.RED
                                }
                            else -> androidx.compose.material3.MaterialTheme.colorScheme.onSurface
                        },
                )
            },
        onItemClick = { item ->
            // 第 2 项：点选后必须先收起菜单，否则菜单会一直停留在屏幕上。
            onDismissRequest()
            onItemClick(item.value)
        },
        anchor = anchor,
        properties = properties,
    )
}

/** 便捷构造：单选列表（带选中高亮）。 */
fun <T> List<T>.toCouiDropdownItems(
    selectedKey: T?,
    label: (T) -> String,
): List<CouiDropdownItem<T>> =
    map { value ->
        CouiDropdownItem(
            value = value,
            label = label(value),
            selected = value == selectedKey,
        )
    }

