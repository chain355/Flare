package dev.dimension.flare.ui.component.platform

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.dimension.flare.ui.component.CouiConicRefreshBar

@Composable
internal actual fun PlatformConicProgressBar(
    visible: Boolean,
    modifier: Modifier,
) {
    if (!visible) return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        PlatformLinearProgressIndicator(modifier = modifier)
        return
    }
    val loop = rememberInfiniteTransition(label = "couiConicLoading")
    val progress by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "couiConicLoadingProgress",
    )
    val accent = MaterialTheme.colorScheme.primary
    CouiConicRefreshBar(
        progress = progress,
        playing = true,
        color = accent,
        trackColor = accent.copy(alpha = 0.18f),
        modifier = modifier.fillMaxWidth().height(28.dp),
    )
}
