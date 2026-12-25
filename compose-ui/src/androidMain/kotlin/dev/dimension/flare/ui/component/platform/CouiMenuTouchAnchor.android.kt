package dev.dimension.flare.ui.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.itos.coui.menu.CouiMenuAnchor
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor

public actual typealias CouiMenuTouchAnchor = CouiMenuAnchor

@Composable
public actual fun rememberCouiMenuTouchAnchor(): CouiMenuTouchAnchor = rememberCouiMenuAnchor()

public actual fun Modifier.couiMenuTouchAnchor(anchor: CouiMenuTouchAnchor): Modifier =
    this.couiMenuAnchor(anchor)
