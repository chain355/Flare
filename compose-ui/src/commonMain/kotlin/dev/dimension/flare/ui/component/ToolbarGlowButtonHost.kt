package dev.dimension.flare.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * 顶栏凝光按钮宿主（expect）：在 COUI 顶栏作用域内渲染与返回键同款的
 * 凝光圆形按钮（Android 实现），否则渲染 Material IconButton。
 * commonMain 组件借此在不引入平台依赖的情况下统一顶栏按钮样式。
 */
@Composable
public expect fun ToolbarGlowButtonHost(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
)
