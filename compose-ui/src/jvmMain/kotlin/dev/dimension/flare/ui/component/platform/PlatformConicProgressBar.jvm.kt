package dev.dimension.flare.ui.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
internal actual fun PlatformConicProgressBar(
    visible: Boolean,
    modifier: Modifier,
) {
    if (visible) PlatformLinearProgressIndicator(modifier = modifier)
}
