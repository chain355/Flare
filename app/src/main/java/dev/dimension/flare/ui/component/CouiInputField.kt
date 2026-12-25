@file:Suppress("DEPRECATION")

package dev.dimension.flare.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.itos.coui.textfield.CouiTextFieldDefaults
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.LocalCouiDarkTheme
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Eye
import compose.icons.fontawesomeicons.solid.EyeSlash

/**
 * COUI 17 原厂下划线输入框：标题/占位/清除按钮/焦点下划线全部由库绘制。
 * 这里保留原有重载签名，所有调用点无需改参数即可切换成新版下划线样式。
 */
@Composable
fun CouiInputField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    label: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    autoFocus: Boolean = false,
) {
    UnderlinedTextField(
        modifier = modifier,
        state = state,
        enabled = enabled,
        autoFocus = autoFocus,
        clearable = true,
        minLines = 1,
        maxLines = if (singleLine) 1 else 5,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        dark = LocalCouiDarkTheme.current == true,
        colors = CouiTextFieldDefaults.underlinedColors(LocalCouiDarkTheme.current == true),
        contentPadding = if (label == null) PaddingValues(horizontal = 16.dp, vertical = 15.dp) else null,
        title = label,
        placeholder = placeholder,
    )
}

@Composable
fun CouiInputField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    autoFocus: Boolean = false,
    textHorizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
) {
    Column(modifier = modifier) {
        if (label != null) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides
                    MaterialTheme.typography.bodySmall.copy(
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            ) {
                Box(modifier = Modifier.padding(start = 16.dp, bottom = 2.dp)) { label() }
            }
        }
        Box {
            UnderlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                state = state,
                enabled = enabled,
                autoFocus = autoFocus,
                clearable = true,
                minLines = 1,
                maxLines = if (singleLine) 1 else 5,
                keyboardOptions = keyboardOptions,
                dark = LocalCouiDarkTheme.current == true,
                colors = CouiTextFieldDefaults.underlinedColors(LocalCouiDarkTheme.current == true),
                contentPadding = PaddingValues(horizontal = textHorizontalPadding, vertical = 15.dp),
                leading = leadingIcon,
                trailing = trailingIcon,
            )
            if (state.text.isEmpty() && placeholder != null) {
                Box(
                    modifier = Modifier.matchParentSize().padding(horizontal = textHorizontalPadding),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalTextStyle provides
                            MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    ) {
                        placeholder()
                    }
                }
            }
        }
        supportingText?.let {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides
                    MaterialTheme.typography.bodySmall.copy(
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            ) {
                Box(modifier = Modifier.padding(top = 4.dp, start = 16.dp)) { it() }
            }
        }
    }
}

@Composable
fun CouiInputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    showPasswordToggle: Boolean = false,
    autoFocus: Boolean = false,
) {
    var passwordVisible by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        if (label != null) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides
                    MaterialTheme.typography.bodySmall.copy(
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            ) {
                Box(modifier = Modifier.padding(start = 16.dp, bottom = 2.dp)) { label() }
            }
        }
        Box {
            UnderlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                autoFocus = autoFocus,
                clearable = true,
                minLines = 1,
                maxLines = if (singleLine) 1 else 5,
                keyboardOptions = keyboardOptions,
                dark = LocalCouiDarkTheme.current == true,
                colors = CouiTextFieldDefaults.underlinedColors(LocalCouiDarkTheme.current == true),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 15.dp),
                visualTransformation =
                    if (visualTransformation != VisualTransformation.None && showPasswordToggle && passwordVisible) {
                        VisualTransformation.None
                    } else {
                        visualTransformation
                    },
                trailing =
                    if (showPasswordToggle) {
                        {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                FAIcon(
                                    imageVector =
                                        if (passwordVisible) {
                                            FontAwesomeIcons.Solid.EyeSlash
                                        } else {
                                            FontAwesomeIcons.Solid.Eye
                                        },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        null
                    },
            )
            if (value.isEmpty() && placeholder != null) {
                Box(
                    modifier = Modifier.matchParentSize().padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalTextStyle provides
                            MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    ) {
                        placeholder()
                    }
                }
            }
        }
        supportingText?.let {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalTextStyle provides
                    MaterialTheme.typography.bodySmall.copy(
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            ) {
                Box(modifier = Modifier.padding(top = 4.dp, start = 16.dp)) { it() }
            }
        }
    }
}
