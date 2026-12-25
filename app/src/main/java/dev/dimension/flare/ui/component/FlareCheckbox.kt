package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox as MaterialCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * COUI 勾选项：几何与切换动效取自 ColorOS coui_btn_check（API 33+），
 * 点击热区与无障碍语义由宿主提供；低版本回退到 Material Checkbox。
 */
@Composable
fun FlareCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Box(
            modifier =
                modifier.toggleable(
                    value = checked,
                    enabled = enabled && onCheckedChange != null,
                    role = Role.Checkbox,
                    interactionSource = interactionSource,
                    indication = null,
                    onValueChange = { onCheckedChange?.invoke(it) },
                ),
        ) {
            com.itos.coui.checkbox.Checkbox(
                checked = checked,
                enabled = enabled,
            )
        }
    } else {
        MaterialCheckbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }
}
