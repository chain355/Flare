package dev.dimension.flare.ui.component.platform

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareMenuDivider
import dev.dimension.flare.ui.component.FlareMenuRow

@Composable
internal actual fun PlatformDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    focusable: Boolean,
    content: @Composable PlatformDropdownMenuScope.() -> Unit,
) {
    // Android 实现统一走 COUI 凝光弹出菜单（有采样源时为毛玻璃表面）。
    FlareDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        content = content,
    )
}

@Composable
internal actual fun PlatformDropdownMenuScope.PlatformDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
    leadingIcon: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    enabled: Boolean,
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        com.itos.coui.menu.rememberCouiWindowBackdrop() != null
    ) {
        // COUI 菜单条目（与首页左上角 COUI ChoiceMenu 同款）：40dp 行高、12dp 内容留白、
        // 无按压涟漪（按压胶囊负责反馈），纯文字列表；统一忽略 leadingIcon。
        FlareMenuRow(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            enabled = enabled,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                text()
            }
            trailingIcon?.invoke()
        }
    } else {
        DropdownMenuItem(
            text = text,
            onClick = onClick,
            modifier = modifier,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            enabled = enabled,
        )
    }
}

@Composable
private fun ProvideItemColor(
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    // 跟随宿主 LocalContentColor：COUI 暗色菜单内为白色，Material 回退分支内为主题色。
    val color =
        if (enabled) {
            androidx.compose.material3.LocalContentColor.current
        } else {
            androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.38f)
        }
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides color,
    ) {
        content()
    }
}

internal actual typealias PlatformDropdownMenuScope = ColumnScope

@Composable
internal actual fun PlatformDropdownMenuScope.PlatformDropdownMenuDivider() {
    // 与 COUI 库菜单分隔区一致：8dp 总高、1dp 细线、水平 12dp 内缩（非命中区）。
    FlareMenuDivider()
}
