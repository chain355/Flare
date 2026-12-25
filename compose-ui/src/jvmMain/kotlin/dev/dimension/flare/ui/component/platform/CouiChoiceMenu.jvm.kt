package dev.dimension.flare.ui.component.platform

import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.dimension.flare.ui.component.FAIcon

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
    if (!expanded) return
    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest, modifier = modifier) {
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
