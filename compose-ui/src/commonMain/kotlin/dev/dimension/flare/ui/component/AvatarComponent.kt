package dev.dimension.flare.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.dimension.flare.data.model.AvatarShape
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.User
import dev.dimension.flare.ui.model.UiMedia
import dev.dimension.flare.ui.theme.PlatformTheme
import dev.dimension.flare.ui.theme.PlatformTypography
import kotlin.math.roundToInt

@Composable
public fun AvatarComponent(
    data: UiMedia.Image?,
    modifier: Modifier = Modifier,
    size: Dp = AvatarComponentDefaults.size,
    contentDescription: String? = null,
) {
    val appearanceSettings = LocalTimelineAppearance.current
    val shape =
        when (appearanceSettings.avatarShape) {
            AvatarShape.CIRCLE -> CircleShape
            AvatarShape.SQUARE -> RoundedCornerShape(4.dp)
        }
    val resolvedModifier =
        Modifier
            .size(size)
            .clip(shape)
            .then(modifier)
    if (data == null || data.url.isBlank()) {
        // 账号资料还没带回头像、或头像地址失效时，不再留一个透明洞；用主题色 + 人形占位。
        Box(
            modifier = resolvedModifier.background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.User,
                contentDescription = contentDescription,
                modifier = Modifier.size(size * 0.5f),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    } else {
        NetworkImage(
            model = data,
            contentDescription = contentDescription,
            modifier = resolvedModifier,
        )
    }
}

public object AvatarComponentDefaults {
    public val size: Dp = 44.dp
    public val compatSize: Dp = 20.dp
    public val shape: Shape
        @Composable get() =
            when (LocalTimelineAppearance.current.avatarShape) {
                AvatarShape.CIRCLE -> CircleShape
                AvatarShape.SQUARE -> RoundedCornerShape(4.dp)
            }
}

public enum class AvatarScaleRole(
    public val baseSize: Dp,
    public val damping: Float,
    public val minSize: Dp,
    public val maxSize: Dp,
) {
    Post(baseSize = 48.dp, damping = 0.45f, minSize = 40.dp, maxSize = 48.dp),
    Standard(baseSize = 44.dp, damping = 0.45f, minSize = 36.dp, maxSize = 44.dp),
    InlineMedium(baseSize = 24.dp, damping = 0.65f, minSize = 20.dp, maxSize = 24.dp),
    Inline(baseSize = 20.dp, damping = 0.7f, minSize = 16.dp, maxSize = 20.dp),
}

public fun AvatarScaleRole.scaledSize(fontScale: Float): Dp {
    val safeScale = if (fontScale.isFinite() && fontScale > 0f) fontScale else 1f
    val dampedScale = 1f + (safeScale - 1f) * damping
    val raw = baseSize.value * dampedScale
    val clamped = raw.coerceIn(minSize.value, maxSize.value)
    return clamped.roundToInt().dp
}

@Composable
public fun effectivePostFontScale(): Float {
    val density = LocalDensity.current
    val postBodySize = PlatformTheme.typography.postBody.fontSize
    return if (postBodySize.isSp) {
        with(density) { postBodySize.toDp().value } / PlatformTypography.baselinePostBodyFontSize
    } else {
        density.fontScale
    }
}

@Composable
public fun scaledAvatarSize(role: AvatarScaleRole): Dp = role.scaledSize(effectivePostFontScale())
