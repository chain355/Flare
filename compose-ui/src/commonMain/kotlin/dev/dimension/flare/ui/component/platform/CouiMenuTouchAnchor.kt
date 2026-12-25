package dev.dimension.flare.ui.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** 不透明触摸锚点：Android 侧映射 COUI CouiMenuAnchor，桌面侧为空实现。 */
public expect class CouiMenuTouchAnchor

@Composable
public expect fun rememberCouiMenuTouchAnchor(): CouiMenuTouchAnchor

public expect fun Modifier.couiMenuTouchAnchor(anchor: CouiMenuTouchAnchor): Modifier
