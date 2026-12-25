package dev.dimension.flare.ui.component.platform

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp

@Composable
internal actual fun PlatformTextField(
    state: TextFieldState,
    modifier: Modifier,
    enabled: Boolean,
    label: @Composable (() -> Unit)?,
    placeholder: @Composable (() -> Unit)?,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    keyboardOptions: KeyboardOptions,
    onKeyboardAction: KeyboardActionHandler?,
    lineLimits: TextFieldLineLimits,
) {
    OutlinedTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        // COUI 胶囊输入框：全圆角形态 + 主题强调色描边，遵循凝光设计的柔和轮廓。
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        // COUI 半透明胶囊材质：静息半透明白/黑，聚焦时描边为主题强调色。
        colors =
            androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0x1A000000),
                unfocusedContainerColor = Color(0x0D000000),
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                unfocusedBorderColor = Color(0x26000000),
            ),
        label = label?.let { { it.invoke() } },
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = lineLimits,
    )
}

@Composable
internal actual fun PlatformUnderlinedTextField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier,
    enabled: Boolean,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    keyboardOptions: KeyboardOptions,
    onKeyboardAction: KeyboardActionHandler?,
) {
    val dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    com.itos.coui.textfield.UnderlinedTextField(
        modifier = modifier,
        state = state,
        enabled = enabled,
        autoFocus = false,
        clearable = true,
        minLines = 1,
        maxLines = 1,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        dark = dark,
        colors = com.itos.coui.textfield.CouiTextFieldDefaults.underlinedColors(dark),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 15.dp),
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = placeholder,
        clearContentDescription = "清除",
        leading = leadingIcon,
        trailing = trailingIcon,
    )
}

@Composable
internal actual fun PlatformSecureTextField(
    state: TextFieldState,
    modifier: Modifier,
    enabled: Boolean,
    label: @Composable (() -> Unit)?,
    placeholder: @Composable (() -> Unit)?,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    keyboardOptions: KeyboardOptions,
    onKeyboardAction: KeyboardActionHandler?,
) {
    OutlinedSecureTextField(
        state = state,
        modifier = modifier,
        enabled = enabled,
        label = label?.let { { it.invoke() } },
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
    )
}
