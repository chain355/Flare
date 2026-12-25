package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.LocalCouiDarkTheme

/**
 * COUI 原生单选弹窗（USB 用途选择同款）：标题 + 单选行 + 底部取消胶囊。
 * API 31 以下或 COUI 关闭时退回 Material 单选弹窗。
 */
@Composable
fun <T : Any> CouiSingleChoiceDialog(
    title: String,
    items: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    message: String? = null,
    cancelText: String = "取消",
) {
    val couiEnabled = CouiRuntime.enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!couiEnabled) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(title) },
            text = {
                Column {
                    items.forEach { (value, label) ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(value) }
                                    .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            RadioButton(selected = value == selected, onClick = null)
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(cancelText) } },
        )
        return
    }
    val dark = LocalCouiDarkTheme.current == true
    val backdrop = rememberCouiWindowBackdrop()
    SingleChoiceDialog(
        visible = true,
        title = title,
        message = message,
        items = items.map { (value, label) -> CouiSingleChoiceItem(value, label) },
        selectedValue = selected ?: items.firstOrNull()?.first,
        onItemSelected = onSelect,
        onDismissRequest = onDismiss,
        actionRows =
            listOf(
                listOf(
                    CouiDialogAction(
                        text = cancelText,
                        onClick = onDismiss,
                    ),
                ),
            ),
        backdrop = backdrop,
        dark = dark,
        colors = CouiDialogDefaults.colors(dark),
        material = CouiDialogDefaults.material(dark),
    )
}
