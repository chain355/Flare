package dev.dimension.flare.ui.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

public actual class CouiMenuTouchAnchor

@Composable
public actual fun rememberCouiMenuTouchAnchor(): CouiMenuTouchAnchor = CouiMenuTouchAnchor()

public actual fun Modifier.couiMenuTouchAnchor(anchor: CouiMenuTouchAnchor): Modifier = this
