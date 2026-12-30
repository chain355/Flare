package dev.dimension.flare.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.data.model.tab.TimelineFilterConfig
import dev.dimension.flare.data.model.tab.TimelinePostContent
import dev.dimension.flare.data.model.tab.TimelinePostKind
import dev.dimension.flare.ui.component.FAIcon
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.ChevronRight
import dev.dimension.flare.ui.screen.settings.CouiSettingsGroup
import dev.dimension.flare.ui.screen.settings.CouiSettingsRawItem
import dev.dimension.flare.ui.screen.settings.CouiSettingsSectionTitle
import dev.dimension.flare.ui.screen.settings.CouiSettingsSwitchItem

@Composable
internal fun TimelineFilterSettingsItem(
    filterConfig: TimelineFilterConfig,
    onClick: () -> Unit,
    shapes: Any? = null,
) {
    CouiSettingsRawItem(
        title = { androidx.compose.material3.Text(text = stringResource(id = R.string.tab_settings_filter_title)) },
        summary = { androidx.compose.material3.Text(text = stringResource(id = R.string.tab_settings_filter_desc)) },
        onClick = onClick,
        trailing = {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                FAIcon(
                    imageVector = FontAwesomeIcons.Solid.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = com.itos.coui.layout.CouiPageDefaults.themeColors().summary,
                )
            }
        },
    )
}

@Composable
internal fun TimelineFilterDialog(
    filterConfig: TimelineFilterConfig,
    onDismissRequest: () -> Unit,
    onConfirm: (TimelineFilterConfig) -> Unit,
) {
    val kindOptions =
        remember {
            listOf(
                TimelinePostKind.Reply,
                TimelinePostKind.Repost,
                TimelinePostKind.Quote,
            )
        }
    val contentOptions =
        remember {
            listOf(
                TimelinePostContent.Text,
                TimelinePostContent.Image,
                TimelinePostContent.Video,
            )
        }
    var selectedKinds by remember(filterConfig) {
        mutableStateOf(kindOptions.filterNot { it in filterConfig.excludedKinds }.toSet())
    }
    var selectedContents by remember(filterConfig) {
        mutableStateOf(contentOptions.filterNot { it in filterConfig.excludedContents }.toSet())
    }
    dev.dimension.flare.ui.component.CouiContentDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.tab_settings_filter_title),
        confirmText = stringResource(id = android.R.string.ok),
        confirmEnabled = true,
        onConfirm = {
            onConfirm(
                TimelineFilterConfig(
                    excludedKinds = kindOptions.filterNot { it in selectedKinds },
                    excludedContents = contentOptions.filterNot { it in selectedContents },
                ),
            )
        },
        dismissText = stringResource(id = android.R.string.cancel),
        onDismiss = onDismissRequest,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                FilterSection(
                    title = stringResource(id = R.string.tab_settings_filter_kind_group),
                    options = kindOptions,
                    selected = selectedKinds,
                    label = ::filterKindLabel,
                    onToggle = { option ->
                        selectedKinds =
                            if (option in selectedKinds) {
                                selectedKinds - option
                            } else {
                                selectedKinds + option
                            }
                    },
                )
                FilterSection(
                    title = stringResource(id = R.string.tab_settings_filter_content_group),
                    options = contentOptions,
                    selected = selectedContents,
                    label = ::filterContentLabel,
                    onToggle = { option ->
                        selectedContents =
                            if (option in selectedContents) {
                                selectedContents - option
                            } else {
                                selectedContents + option
                            }
                    },
                )
            }
        },
    )
}

@Composable
private fun <T> FilterSection(
    title: String,
    options: List<T>,
    selected: Set<T>,
    label: @Composable (T) -> String,
    onToggle: (T) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        CouiSettingsSectionTitle(title = title)
        CouiSettingsGroup(inset = true) {
            options.forEach { option ->
                CouiSettingsSwitchItem(
                    title = label(option),
                    checked = option in selected,
                    onCheckedChange = { onToggle(option) },
                )
            }
        }
    }
}

@Composable
private fun filterKindLabel(kind: TimelinePostKind): String =
    when (kind) {
        TimelinePostKind.Reply -> stringResource(id = R.string.tab_settings_filter_reply)
        TimelinePostKind.Repost -> stringResource(id = R.string.tab_settings_filter_repost)
        TimelinePostKind.Quote -> stringResource(id = R.string.tab_settings_filter_quote)
        TimelinePostKind.Original -> error("Original is not exposed in timeline filter UI")
    }

@Composable
private fun filterContentLabel(content: TimelinePostContent): String =
    when (content) {
        TimelinePostContent.Text -> stringResource(id = R.string.tab_settings_filter_text_only)
        TimelinePostContent.Image -> stringResource(id = R.string.tab_settings_filter_image)
        TimelinePostContent.Video -> stringResource(id = R.string.tab_settings_filter_video)
        TimelinePostContent.Other -> error("Other is not exposed in timeline filter UI")
    }
