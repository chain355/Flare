package dev.dimension.flare.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

/**
 * COUI 单选框兼容封装：签名对齐 Material3 `RadioButton`（含 onClick / interactionSource），
 * 内部使用 com.itos.coui.radiobutton.RadioButton（凝光填色，随主题强调色）。
 * 点击热区与涟漪由外层圆形容器提供，与单选组语义保持一致。
 */
@Composable
fun FlareRadioButton(
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    if (onClick == null) {
        com.itos.coui.radiobutton.RadioButton(
            selected = selected,
            enabled = enabled,
            modifier = modifier,
        )
    } else {
        Box(
            modifier =
                modifier
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource ?: remember { MutableInteractionSource() },
                        indication = androidx.compose.foundation.LocalIndication.current,
                        enabled = enabled,
                        onClick = onClick,
                    ).padding(2.dp),
        ) {
            com.itos.coui.radiobutton.RadioButton(
                selected = selected,
                enabled = enabled,
            )
        }
    }
}
