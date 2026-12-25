package dev.dimension.flare.ui.component.platform

import android.os.Build
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.rememberCouiWindowBackdrop
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.theme.PlatformContentColor

@Composable
public actual fun <T> CouiChoiceMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<CouiMenuEntry<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier,
    headerText: String?,
    anchor: CouiMenuTouchAnchor?,
) {
    val couiEnabled =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && rememberCouiWindowBackdrop() != null
    if (couiEnabled) {
        val menuIconTint = PlatformContentColor.current
        Menu(
            modifier = modifier,
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            items =
                items.map { entry ->
                    CouiMenuItem(
                        value = entry.value,
                        text = entry.text,
                        icon = entry.icon,
                        selected = entry.selected,
                        enabled = entry.enabled,
                        checked = entry.checked,
                        dividerBefore = entry.dividerBefore,
                        iconTint = entry.iconTint ?: menuIconTint,
                    )
                },
            onItemClick = { item ->
                onSelect(item.value)
                onDismissRequest()
            },
            headerText = headerText,
            anchor = anchor,
        )
    } else {
        if (!expanded) return
        DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest, modifier = modifier) {
            headerText?.let {
                DropdownMenuItem(text = { Text(it) }, onClick = {}, enabled = false)
            }
            items.forEach { entry ->
                DropdownMenuItem(
                    text = { Text(entry.text) },
                    onClick = {
                        onSelect(entry.value)
                        onDismissRequest()
                    },
                    leadingIcon =
                        entry.icon?.let { icon ->
                            { FAIcon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        },
                    enabled = entry.enabled,
                )
            }
        }
    }
}
