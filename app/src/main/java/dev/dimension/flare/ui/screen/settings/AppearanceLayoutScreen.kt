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
import dev.dimension.flare.data.model.GalleryContentDisplay
import dev.dimension.flare.data.model.PostActionStyle
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.data.model.appearance.AppearanceKeys
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.status.StatusItem
import dev.dimension.flare.ui.model.onSuccess
import kotlinx.collections.immutable.persistentMapOf
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceLayoutScreen(
    onBack: () -> Unit,
    toPostActionLayout: () -> Unit,
) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val state by producePresenter { appearancePresenter() }
    val globalAppearance = LocalGlobalAppearance.current
    val timelineAppearance = LocalTimelineAppearance.current
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.settings_appearance_layout_group_title))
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
            CouiSettingsGroup {
                CouiSettingsSwitchItem(
                    title = stringResource(id = R.string.settings_appearance_deck_mode),
                    summary = stringResource(id = R.string.settings_appearance_deck_mode_description),
                    checked = globalAppearance.deckMode,
                    onCheckedChange = {
                        state.update(AppearanceKeys.DeckMode, it)
                    },
                )
                CouiSettingsDivider()
                SingleChoiceSettingsItem(
                    headline = { Text(text = stringResource(id = R.string.settings_appearance_timeline_display_mode)) },
                    supporting = { Text(text = stringResource(id = R.string.settings_appearance_timeline_display_mode_description)) },
                    items =
                        persistentMapOf(
                            TimelineDisplayMode.Card to stringResource(id = R.string.settings_appearance_timeline_display_mode_card),
                            TimelineDisplayMode.Plain to stringResource(id = R.string.settings_appearance_timeline_display_mode_plain),
                            TimelineDisplayMode.Gallery to stringResource(id = R.string.settings_appearance_timeline_display_mode_gallery),
                        ),
                    selected = timelineAppearance.timelineDisplayMode,
                    onSelected = {
                        state.update(AppearanceKeys.TimelineDisplayMode, it)
                    },
                )
                CouiSettingsDivider()
                SingleChoiceSettingsItem(
                    headline = { Text(text = stringResource(id = R.string.settings_appearance_gallery_content_display)) },
                    supporting = { Text(text = stringResource(id = R.string.settings_appearance_gallery_content_display_description)) },
                    items =
                        persistentMapOf(
                            GalleryContentDisplay.Auto to
                                stringResource(id = R.string.settings_appearance_gallery_content_display_auto),
                            GalleryContentDisplay.Show to
                                stringResource(id = R.string.settings_appearance_gallery_content_display_show),
                            GalleryContentDisplay.Hide to
                                stringResource(id = R.string.settings_appearance_gallery_content_display_hide),
                        ),
                    selected = timelineAppearance.galleryContentDisplay,
                    onSelected = {
                        state.update(AppearanceKeys.GalleryContentDisplay, it)
                    },
                )
            }

            state.sampleStatus.onSuccess { sample ->
                Column(
                    modifier =
                        Modifier
                            .padding(top = 16.dp, start = 16.dp, end = 16.dp)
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
                    title = stringResource(id = R.string.settings_appearance_full_width_post),
                    summary = stringResource(id = R.string.settings_appearance_full_width_post_description),
                    checked = timelineAppearance.fullWidthPost,
                    onCheckedChange = {
                        state.update(AppearanceKeys.FullWidthPost, it)
                    },
                )
                AnimatedVisibility(timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                    Column {
                        CouiSettingsDivider()
                        CouiSettingsSwitchItem(
                            title = stringResource(id = R.string.settings_appearance_show_numbers),
                            summary = stringResource(id = R.string.settings_appearance_show_numbers_description),
                            checked = timelineAppearance.showNumbers,
                            onCheckedChange = {
                                state.update(AppearanceKeys.ShowNumbers, it)
                            },
                        )
                        CouiSettingsDivider()
                        CouiSettingsSwitchItem(
                            title = stringResource(id = R.string.settings_post_action_fixed_width),
                            summary = stringResource(id = R.string.settings_post_action_fixed_width_description),
                            checked = timelineAppearance.postActionFixedWidth,
                            onCheckedChange = {
                                state.update(AppearanceKeys.PostActionFixedWidth, it)
                            },
                        )
                        CouiSettingsDivider()
                        CouiSettingsItem(
                            title = stringResource(id = R.string.settings_appearance_post_action_layout),
                            summary = stringResource(id = R.string.settings_appearance_post_action_layout_description),
                            onClick = toPostActionLayout,
                        )
                    }
                }
            }
        }
    }
}
