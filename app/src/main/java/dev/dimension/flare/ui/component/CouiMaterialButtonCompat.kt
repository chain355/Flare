package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button as MaterialButton
import androidx.compose.material3.FilledTonalButton as MaterialFilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton as MaterialOutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Material3 `Button` / `OutlinedButton` / `FilledTonalButton` 的 COUI 原生胶囊替身。
 *
 * 通过 import 别名接入：COUI 启用且 API 33+ 时统一渲染
 * `com.itos.coui.button.Button`（纯色材质 + 凝光 + 轮廓光 + 跟手形变），
 * 低版本或安全模式回退到原 Material 按钮。接受并忽略 Material 的 colors/shape 等参数，
 * 避免调用方为了换按钮而改动布局代码。
 */
@Composable
fun CouiPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: Any? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    interactionSource: MutableInteractionSource? = null,
    accentColor: Color? = null,
    content: @Composable RowScope.() -> Unit,
) {
    CouiCompatButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentPadding = contentPadding,
        style = com.itos.coui.button.CouiButtonStyle.Primary,
        accentColor = accentColor,
        content = content,
    ) {
        MaterialButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = contentPadding,
            content = content,
        )
    }
}

@Composable
fun CouiOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: Any? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    CouiCompatButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentPadding = contentPadding,
        style = com.itos.coui.button.CouiButtonStyle.Secondary,
        content = content,
    ) {
        MaterialOutlinedButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            border = border,
            contentPadding = contentPadding,
            content = content,
        )
    }
}

@Composable
fun CouiFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape? = null,
    shapes: Any? = null,
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    CouiCompatButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentPadding = contentPadding,
        style = com.itos.coui.button.CouiButtonStyle.Secondary,
        content = content,
    ) {
        MaterialFilledTonalButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            contentPadding = contentPadding,
            content = content,
        )
    }
}

@Composable
private fun CouiCompatButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    contentPadding: PaddingValues,
    style: com.itos.coui.button.CouiButtonStyle,
    content: @Composable RowScope.() -> Unit,
    accentColor: Color? = null,
    fallback: @Composable () -> Unit,
) {
    val couiEnabled = CouiRuntime.enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    if (!couiEnabled) {
        fallback()
        return
    }
    val dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val accent = accentColor ?: MaterialTheme.colorScheme.primary
    com.itos.coui.button.Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        dark = dark,
        style = style,
        colors =
            if (style == com.itos.coui.button.CouiButtonStyle.Primary) {
                com.itos.coui.button.CouiButtonDefaults.primaryColors(accent)
            } else {
                com.itos.coui.button.CouiButtonDefaults.secondaryColors(dark)
            },
        themeTint = accent,
        backdrop = null,
        contentPadding = contentPadding,
    ) {
        content()
    }
}
