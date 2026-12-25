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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.dimension.flare.data.model.AvatarShape
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.User
import dev.dimension.flare.ui.model.UiMedia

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
}
