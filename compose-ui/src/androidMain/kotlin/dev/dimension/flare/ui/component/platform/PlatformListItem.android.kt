package dev.dimension.flare.ui.component.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Item

@Composable
internal actual fun PlatformListItem(
    headlineContent: @Composable (() -> Unit),
    modifier: Modifier,
    leadingContent: @Composable (() -> Unit),
    supportingContent: @Composable (() -> Unit),
    trailingContent: @Composable (() -> Unit),
) {
    Item(
        modifier = modifier.fillMaxWidth(),
        title = headlineContent,
        summary = supportingContent,
        icon = leadingContent,
        trailing = trailingContent,
        onClick = {},
        contentPadding =
            PaddingValues(
                horizontal = CouiPageDefaults.rowPadding,
                vertical = CouiPageDefaults.contentPadding,
            ),
    )
}

@Composable
internal actual fun PlatformSegmentedListItem(
    headlineContent: @Composable (() -> Unit),
    index: Int,
    totalCount: Int,
    modifier: Modifier,
    leadingContent: @Composable (() -> Unit),
    supportingContent: @Composable (() -> Unit),
    trailingContent: @Composable (() -> Unit),
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    onLongClickLabel: String?,
) {
    val colors = CouiPageDefaults.themeColors()
    val radius = CouiPageDefaults.shape.radius
    val top = if (index <= 0) radius else 0.dp
    val bottom = if (index >= totalCount - 1) radius else 0.dp
    val shape =
        RoundedCornerShape(
            topStart = top,
            topEnd = top,
            bottomStart = bottom,
            bottomEnd = bottom,
        )
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.card),
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (index > 0) {
                Divider()
            }
            Item(
                modifier = Modifier.fillMaxWidth(),
                title = headlineContent,
                summary = supportingContent,
                icon = leadingContent,
                trailing = trailingContent,
                onClick = onClick,
                contentPadding =
                    PaddingValues(
                        horizontal = CouiPageDefaults.rowPadding,
                        vertical = CouiPageDefaults.contentPadding,
                    ),
            )
        }
    }
}
