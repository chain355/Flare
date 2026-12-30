package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.PuzzlePiece
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.FAIcon
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle

/**
 * 插件条目内容（不带独立卡片）：外层由调用方放进同一个 CouiSettingsGroup，形成整张大卡片。
 *
 * - 已安装列表：图标、标题/说明、右侧操作按钮垂直中线对齐。
 * - 云端仓库列表：首行「图标 + 标题 + 操作按钮」垂直中线对齐；说明等文本在下方单独成行，并与图标左对齐。
 */
@Composable
internal fun PluginListRow(
    name: String,
    iconPath: String?,
    source: String,
    sourceUrl: String?,
    version: String?,
    updatedAt: String?,
    actions: @Composable RowScope.() -> Unit,
    description: String? = null,
    details: @Composable () -> Unit = {},
    marketplaceLayout: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (sourceUrl != null) {
                        Modifier.clickable(onClickLabel = stringResource(R.string.plugin_marketplace_repository)) {
                            uriHandler.openUri(sourceUrl)
                        }
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    },
                ),
    ) {
        val compact = maxWidth < 280.dp
        val gap = if (compact) 6.dp else 10.dp
        val maxActionsWidth = (maxWidth / 2).coerceAtLeast(96.dp)
        val iconSize = if (compact) 28.dp else 40.dp

        if (marketplaceLayout) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    PluginRowIcon(iconPath = iconPath, iconSize = iconSize)
                    Box(modifier = Modifier.weight(1f)) {
                        CouiText(text = name, kind = CouiTextKind.ItemTitle)
                    }
                    Row(
                        modifier = Modifier.widthIn(max = maxActionsWidth),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
                PluginTextBlock(
                    source = source,
                    sourceUrl = sourceUrl,
                    version = version,
                    updatedAt = updatedAt,
                    description = description,
                    details = details,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    PluginRowIcon(iconPath = iconPath, iconSize = iconSize)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CouiText(text = name, kind = CouiTextKind.ItemTitle)
                        PluginTextBlock(
                            source = source,
                            sourceUrl = sourceUrl,
                            version = version,
                            updatedAt = updatedAt,
                            description = description,
                            details = details,
                        )
                    }
                }
                Row(
                    modifier = Modifier.widthIn(max = maxActionsWidth),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
    }
}

@Composable
private fun PluginRowIcon(
    iconPath: String?,
    iconSize: Dp,
) {
    Box(
        modifier =
            Modifier
                .size(iconSize)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (iconPath.isNullOrBlank()) {
            FAIcon(FontAwesomeIcons.Solid.PuzzlePiece, contentDescription = null)
        } else {
            AsyncImage(
                model = File(iconPath),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal fun pluginCardShape(
    index: Int,
    count: Int,
    radius: Dp = 20.dp,
): Shape {
    val top = if (index <= 0) radius else 0.dp
    val bottom = if (index >= count - 1) radius else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
private fun PluginTextBlock(
    source: String,
    sourceUrl: String?,
    version: String?,
    updatedAt: String?,
    description: String?,
    details: @Composable () -> Unit,
) {
    if (!description.isNullOrBlank()) {
        CouiText(text = description, kind = CouiTextKind.ItemSummary)
    }
    if (!sourceUrl.isNullOrBlank()) {
        val linkStyle = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
        Text(
            buildAnnotatedString {
                withLink(LinkAnnotation.Url(sourceUrl, TextLinkStyles(linkStyle))) { append(source) }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    } else if (source.isNotBlank()) {
        CouiText(text = source, kind = CouiTextKind.ItemSummary)
    }
    PluginReleaseMetadata(version, updatedAt)
    details()
}

@Composable
private fun PluginReleaseMetadata(
    version: String?,
    updatedAt: String?,
) {
    val locale = LocalConfiguration.current.locales[0]
    val date =
        remember(updatedAt, locale) {
            updatedAt?.let {
                try {
                    LocalDate.parse(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
                } catch (_: DateTimeParseException) {
                    null
                }
            }
        }
    if (version.isNullOrBlank() && date == null) return
    val updated = date?.let { stringResource(R.string.plugin_updated_at, it) }
    Text(
        text =
            buildAnnotatedString {
                if (!version.isNullOrBlank()) withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append("v$version") }
                if (updated != null) {
                    if (length > 0) append(" · ")
                    append(updated)
                }
            },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
