package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.input.TextFieldState
import kotlinx.coroutines.flow.distinctUntilChanged
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.LocalCouiDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * COUI 原生输入弹窗（更改手机名称同款）：标题 + 说明 + 输入框/清除按钮 + 取消/保存，
 * 打开即 autoFocus 拉起输入法。API 31 以下或 COUI 关闭时退回 Material 输入弹窗，
 * 并在首帧请求焦点，保证键盘同样自动弹出。
 */
@Composable
fun CouiInputDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    message: String? = null,
    placeholder: String = "",
    confirmText: String = "保存",
    cancelText: String = "取消",
    confirmEnabled: Boolean = value.isNotBlank(),
) {
    val couiEnabled = CouiRuntime.enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!couiEnabled) {
        val focusRequester = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    placeholder = { Text(placeholder) },
                    singleLine = false,
                    keyboardOptions = KeyboardOptions(),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text(confirmText) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(cancelText) }
            },
        )
        return
    }
    val dark = LocalCouiDarkTheme.current == true
    val backdrop = rememberCouiWindowBackdrop()
    // COUI 17 的 InputDialog 直接持有 TextFieldState；外部 String 状态在这里同步。
    val field = remember { TextFieldState(value) }
    LaunchedEffect(value) {
        if (field.text.toString() != value) {
            field.edit {
                replace(0, length, value)
            }
        }
    }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }
            .distinctUntilChanged()
            .collect(onValueChange)
    }
    // 第 3 项：COUI 的 Dialog 支持 visible 状态；先保留组合播放退场，再回调业务，
    // 避免调用方立刻把整个 composable 移出组合导致弹窗硬消失。
    var dialogVisible by remember { mutableStateOf(true) }
    var closing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun close(action: () -> Unit) {
        if (closing) return
        closing = true
        dialogVisible = false
        scope.launch {
            delay(300)
            action()
        }
    }
    val dialogColors = CouiDialogDefaults.colors(dark)
    Dialog(
        onDismissRequest = { close(onDismiss) },
        visible = dialogVisible,
        title = title,
        confirmAction =
            CouiDialogAction(
                text = confirmText,
                onClick = { close(onConfirm) },
                enabled = confirmEnabled,
                style = CouiDialogActionStyle.Primary,
                colors = CouiDialogDefaults.primaryActionColors(MaterialTheme.colorScheme.primary),
            ),
        dismissAction = CouiDialogAction(text = cancelText, onClick = { close(onDismiss) }),
        backdrop = backdrop,
        dark = dark,
        colors = dialogColors,
        material = CouiDialogDefaults.material(dark),
    ) {
        // 第 4 项：说明文案与输入框统一使用弹窗 24dp 内容边距；
        // 输入框自身水平内边距归零，下划线不再比说明文案短。
        if (!message.isNullOrEmpty()) {
            Text(
                text = message,
                color = dialogColors.message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(horizontal = CouiDialogDefaults.contentPadding).padding(bottom = 4.dp),
            )
        }
        // 第 6 项：COUI UnderlinedTextField 内部有固定 16dp 行内边距，外层再补边距会
        // 让文字和下划线一起偏移，永远对不齐说明文案。这里改为同视觉的原生下划线输入：
        // 文本、下划线和说明文案共用同一 24dp 内容起点，宽度随弹窗撑满，不写死。
        CouiDialogUnderlinedField(
            field = field,
            placeholder = placeholder,
            enabled = dialogVisible,
            dark = dark,
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CouiDialogUnderlinedField(
    field: TextFieldState,
    placeholder: String,
    enabled: Boolean,
    dark: Boolean,
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = CouiDialogDefaults.contentPadding)
                .padding(bottom = 18.dp),
    ) {
        BasicTextField(
            value = field.text.toString(),
            onValueChange = { new ->
                field.edit {
                    replace(0, length, new)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            decorationBox = { inner ->
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp)) {
                    if (field.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    inner()
                }
            },
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.8f else 0.3f),
            thickness = 1.dp,
        )
    }
}
