package dev.dimension.flare.ui.component

import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** 桌面端无 COUI：与 Material IconButton 完全一致。 */
@Composable
public actual fun ToolbarGlowButtonHost(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier) {
        content()
    }
}
