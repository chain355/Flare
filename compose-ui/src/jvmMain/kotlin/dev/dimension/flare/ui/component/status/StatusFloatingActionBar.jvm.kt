package dev.dimension.flare.ui.component.status

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.dimension.flare.data.datasource.microblog.ActionMenu
import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.model.ClickContext
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.roundToInt

/** 桌面端兜底：无 COUI 材质，用 Material 表面呈现同一套悬浮操作栏。 */
@Composable
internal actual fun StatusFloatingActionBar(
    items: ImmutableList<ActionMenu>,
    anchorToken: Any?,
    onDismiss: () -> Unit,
    onItemClickOverride: ((ActionMenu.Item) -> Boolean)?,
) {
    val anchor = Offset.Zero
    val entries = remember(items) { items.floatingBarItems() }
    if (entries.isEmpty()) return
    val uriHandler = LocalUriHandler.current
    val density = LocalDensity.current
    Popup(
        alignment = Alignment.TopStart,
        offset =
            IntOffset(
                (anchor.x - with(density) { 80.dp.toPx() }).toInt().coerceAtLeast(0),
                (anchor.y + with(density) { 8.dp.toPx() }).roundToInt(),
            ),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.widthIn(max = 300.dp).padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                entries.forEach { item ->
                    Column(
                        modifier =
                            Modifier
                                .widthIn(min = 56.dp)
                                .clickable {
                                    onDismiss()
                                    if (onItemClickOverride?.invoke(item) == true) return@clickable
                                    item.onClicked.invoke(
                                        ClickContext(launcher = { url -> uriHandler.openUri(url) }),
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        item.icon?.toImageVector()?.let { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = item.text?.asString(),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        item.text?.asString()?.let { label ->
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal actual fun rememberStatusMenuAnchorToken(): Any? = null

internal actual fun Modifier.statusMenuAnchorToken(token: Any?): Modifier = this

internal actual fun openStatusMenuToken(
    token: Any?,
    onOpen: () -> Unit,
) {
    onOpen()
}
