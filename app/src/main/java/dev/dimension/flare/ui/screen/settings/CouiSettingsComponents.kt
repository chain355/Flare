package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.switch.Switch
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.text.rememberCouiTextStyle
import dev.dimension.flare.ui.component.CouiChoiceMenu
import dev.dimension.flare.ui.component.CouiSelectArrowIcon
import dev.dimension.flare.ui.component.FAIcon
import kotlinx.collections.immutable.ImmutableMap

/**
 * 设置页统一使用 COUI 17 的 Group / Item / Divider；Group 自带 16dp 边距和卡片底色，
 * 因此页面外层不要再叠水平 padding，也不要再传 Material 的 Surface 底色。
 */
@Composable
internal fun CouiSettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    inset: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!inset) {
        Group(
            modifier = modifier.fillMaxWidth(),
            title = title,
            footer = footer,
            colors = CouiPageDefaults.themeColors(),
            content = content,
        )
    } else {
        val colors = CouiPageDefaults.themeColors()
        val topSpacing =
            if (title != null) {
                CouiPageDefaults.categoryTopSpacing
            } else {
                CouiPageDefaults.groupSpacing
            }
        Column(modifier = modifier.fillMaxWidth().padding(top = topSpacing)) {
            title?.let {
                CouiText(
                    text = it,
                    kind = CouiTextKind.GroupTitle,
                    color = colors.summary,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                )
            }
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(CouiPageDefaults.shape)
                        .background(colors.card),
                content = content,
            )
            footer?.let {
                CouiText(
                    text = it,
                    kind = CouiTextKind.ItemSummary,
                    color = colors.summary,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        }
    }
}

/** 连续大卡片的分段形状：首尾段保留 COUI Group 圆角，中间段为直角。 */
internal fun couiCardShape(
    index: Int,
    count: Int,
    radius: Dp = CouiPageDefaults.shape.radius,
): Shape {
    val top = if (index <= 0) radius else 0.dp
    val bottom = if (index >= count - 1) radius else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/** 模拟 COUI Group 卡片的单段背景：16dp 页边距 + 卡片底色 + 24dp 圆角。 */
@Composable
internal fun Modifier.couiCardSegment(
    index: Int,
    count: Int,
    horizontalMargin: Dp = CouiPageDefaults.horizontalMargin,
): Modifier {
    val colors = CouiPageDefaults.themeColors()
    return this
        .padding(horizontal = horizontalMargin)
        .clip(couiCardShape(index, count))
        .background(colors.card)
}

/** 与 COUI Group title 同款的模块名排版，用于无法直接传入 Group(title) 的分段页面。 */
@Composable
internal fun CouiSettingsSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    val colors = CouiPageDefaults.themeColors()
    CouiText(
        text = title,
        kind = CouiTextKind.GroupTitle,
        color = colors.summary,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    )
}

@Composable
internal fun CouiSettingsDivider() {
    Divider()
}

@Composable
internal fun CouiSettingsItem(
    title: String,
    summary: String? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues =
        PaddingValues(
            horizontal = CouiPageDefaults.rowPadding,
            vertical = CouiPageDefaults.contentPadding,
        ),
) {
    val colors = CouiPageDefaults.themeColors()
    val titleSlot: @Composable () -> Unit = {
        CouiText(
            text = title,
            kind = CouiTextKind.ItemTitle,
            color = if (enabled) colors.title else colors.disabled,
        )
    }
    val summarySlot: (@Composable () -> Unit)? =
        summary?.let {
            {
                CouiText(
                    text = it,
                    kind = CouiTextKind.ItemSummary,
                    color = if (enabled) colors.summary else colors.disabled,
                )
            }
        }
    val click = onClick ?: {}
    val summaryContent: @Composable () -> Unit = summarySlot ?: {}
    if (icon != null) {
        Item(
            modifier = modifier,
            icon = icon,
            iconSize = 40.dp,
            summary = summaryContent,
            trailing = trailing ?: {},
            onClick = click,
            enabled = enabled,
            contentPadding = contentPadding,
            title = titleSlot,
        )
    } else {
        Item(
            modifier = modifier,
            summary = summaryContent,
            trailing = trailing ?: {},
            onClick = click,
            enabled = enabled,
            contentPadding = contentPadding,
            title = titleSlot,
        )
    }
}


@Composable
internal fun CouiSettingsRawItem(
    title: @Composable () -> Unit,
    summary: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues =
        PaddingValues(
            horizontal = CouiPageDefaults.rowPadding,
            vertical = CouiPageDefaults.contentPadding,
        ),
) {
    val click = onClick ?: {}
    val colors = CouiPageDefaults.themeColors()
    val titleStyle = rememberCouiTextStyle(CouiTextKind.ItemTitle)
    val summaryStyle = rememberCouiTextStyle(CouiTextKind.ItemSummary)
    val titleColor = if (enabled) colors.title else colors.disabled
    val summaryColor = if (enabled) colors.summary else colors.disabled
    val titleContent: @Composable () -> Unit = {
        CompositionLocalProvider(
            LocalTextStyle provides titleStyle,
            LocalContentColor provides titleColor,
        ) {
            title()
        }
    }
    val summaryContent: @Composable () -> Unit = {
        if (summary != null) {
            CompositionLocalProvider(
                LocalTextStyle provides summaryStyle,
                LocalContentColor provides summaryColor,
            ) {
                summary()
            }
        }
    }
    if (icon != null) {
        Item(
            modifier = modifier,
            icon = icon,
            iconSize = 40.dp,
            summary = summaryContent,
            trailing = trailing ?: {},
            onClick = click,
            enabled = enabled,
            contentPadding = contentPadding,
            title = titleContent,
        )
    } else {
        Item(
            modifier = modifier,
            summary = summaryContent,
            trailing = trailing ?: {},
            onClick = click,
            enabled = enabled,
            contentPadding = contentPadding,
            title = titleContent,
        )
    }
}

@Composable
internal fun CouiSettingsSwitchItem(
    title: String,
    summary: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    CouiSettingsItem(
        title = title,
        summary = summary,
        modifier = modifier,
        enabled = enabled,
        icon = icon,
        onClick = { onCheckedChange(!checked) },
        trailing = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

/** 兼容旧调用名：把单选行迁移到 COUI Item + Menu，shapes 参数保留但不再参与绘制。 */
@Composable
internal fun <T> SingleChoiceSettingsItem(
    headline: @Composable () -> Unit,
    supporting: @Composable () -> Unit,
    items: ImmutableMap<T, String>,
    selected: T,
    onSelected: (T) -> Unit,
    shapes: Any? = null,
    modifier: Modifier = Modifier,
    /** 行尾展示的文本兜底（selected 不在 items 里时，如「请选择」/加载中）。 */
    selectedLabel: String? = null,
    /** 可选项为空（如模型列表仍在加载）时置灰整行。 */
    enabled: Boolean = true,
) {
    var showMenu by remember { mutableStateOf(false) }
    val menuAnchor = rememberCouiMenuAnchor()
    val colors = CouiPageDefaults.themeColors()
    val titleStyle = rememberCouiTextStyle(CouiTextKind.ItemTitle)
    val summaryStyle = rememberCouiTextStyle(CouiTextKind.ItemSummary)
    val titleColor = if (enabled) colors.title else colors.disabled
    val summaryColor = if (enabled) colors.summary else colors.disabled
    Box(modifier = modifier.fillMaxWidth()) {
        Item(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .couiMenuAnchor(menuAnchor),
            title = {
                CompositionLocalProvider(
                    LocalTextStyle provides titleStyle,
                    LocalContentColor provides titleColor,
                ) {
                    headline()
                }
            },
            summary = {
                CompositionLocalProvider(
                    LocalTextStyle provides summaryStyle,
                    LocalContentColor provides summaryColor,
                ) {
                    supporting()
                }
            },
            onClick = {
                if (enabled) {
                    menuAnchor.open { showMenu = true }
                }
            },
            enabled = enabled,
            trailing = {
                Row(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = enabled) {
                                if (enabled) {
                                    menuAnchor.open { showMenu = true }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CouiText(
                        text = selectedLabel ?: items[selected] ?: "",
                        kind = CouiTextKind.ItemValue,
                        color = if (enabled) colors.summary else colors.disabled,
                    )
                    FAIcon(
                        imageVector = CouiSelectArrowIcon,
                        contentDescription = null,
                        tint = if (enabled) colors.summary else colors.disabled,
                        modifier = Modifier.size(width = 12.dp, height = 20.dp),
                    )
                }
                CouiChoiceMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    items = items.map { (value, label) -> value to label },
                    selectedKey = selected,
                    onSelect = { onSelected(it) },
                    anchor = menuAnchor,
                )
            },
        )
    }
}
