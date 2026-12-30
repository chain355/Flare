package dev.dimension.flare.ui.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.data.model.appearance.AppearanceKeys
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.status.StatusItem
import dev.dimension.flare.ui.model.isSuccess
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.invoke
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceDisplayScreen(onBack: () -> Unit) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val state by producePresenter { appearancePresenter() }
    val timelineAppearance = LocalTimelineAppearance.current
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.settings_appearance_display_group_title))
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
                scrollBehavior = topAppBarScrollBehavior,
            )
        },
        modifier =
            Modifier
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
    ) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(it)
                    .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            state.sampleStatus.onSuccess { sample ->
                Column(
                    modifier =
                        Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface),
                ) {
                    StatusItem(
                        sample,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface),
                    )
                }
            }
            CouiSettingsGroup {
                CouiSettingsSwitchItem(
                    title = stringResource(id = R.string.settings_appearance_absolute_timestamp),
                    summary = stringResource(id = R.string.settings_appearance_absolute_timestamp_description),
                    checked = timelineAppearance.absoluteTimestamp,
                    onCheckedChange = {
                        state.update(AppearanceKeys.AbsoluteTimestamp, it)
                    },
                )
                CouiSettingsDivider()
                CouiSettingsSwitchItem(
                    title = stringResource(id = R.string.settings_appearance_show_platform_logo),
                    summary = stringResource(id = R.string.settings_appearance_show_platform_logo_description),
                    checked = timelineAppearance.showPlatformLogo,
                    onCheckedChange = {
                        state.update(AppearanceKeys.ShowPlatformLogo, it)
                    },
                )
                CouiSettingsDivider()
                CouiSettingsSwitchItem(
                    title = stringResource(id = R.string.settings_appearance_show_reactions),
                    summary = stringResource(id = R.string.settings_appearance_show_reactions_description),
                    checked = timelineAppearance.showEmojiReactions,
                    onCheckedChange = {
                        state.update(AppearanceKeys.ShowEmojiReactions, it)
                    },
                )
                CouiSettingsDivider()
                CouiSettingsSwitchItem(
                    title = stringResource(id = R.string.settings_appearance_show_link_previews),
                    summary = stringResource(id = R.string.settings_appearance_show_link_previews_description),
                    checked = timelineAppearance.showLinkPreview,
                    onCheckedChange = {
                        state.update(AppearanceKeys.ShowLinkPreview, it)
                    },
                )
                AnimatedVisibility(visible = timelineAppearance.showLinkPreview) {
                    Column {
                        CouiSettingsDivider()
                        CouiSettingsSwitchItem(
                            title = stringResource(id = R.string.settings_appearance_compat_link_previews),
                            summary = stringResource(id = R.string.settings_appearance_compat_link_previews_description),
                            checked = timelineAppearance.compatLinkPreview,
                            onCheckedChange = {
                                state.update(AppearanceKeys.CompatLinkPreview, it)
                            },
                        )
                    }
                }
            }
        }
    }
}
