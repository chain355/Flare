package dev.dimension.flare.ui.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties

/**
 * 应用内统一弹窗。
 *
 * 说明：此前封装为 COUI Dialog（要求 actionRows 1~4 行），但本组件签名是「按钮槽位」而非
 * 「字符串动作」，无法安全转换为 CouiDialogAction，传空行会直接触发
 * 「操作行数必须在 1 到 4 之间」崩溃（导入数据确认框即此成因）。
 * 现回退为 Material3 AlertDialog，签名与调用方完全兼容。
 */
@Composable
fun CouiAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = AlertDialogDefaults.shape,
        properties = properties,
    )
}
