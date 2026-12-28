package dev.dimension.flare.ui.screen.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import dev.dimension.flare.ui.theme.segmentedShapes2
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import com.itos.coui.switch.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.data.model.BottomBarBehavior
import dev.dimension.flare.data.model.BottomBarStyle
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
import dev.dimension.flare.ui.model.isSuccess
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.theme.first
import dev.dimension.flare.ui.theme.item
import dev.dimension.flare.ui.theme.last
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.persistentMapOf
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
                    .padding(horizontal = screenHorizontalPadding)
                    .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                SegmentedListItem(
                    colors = settingsRowColors(),
                    onClick = {
                        state.update(AppearanceKeys.DeckMode, !globalAppearance.deckMode)
                    },
                    shapes = ListItemDefaults.first(),
                    content = {
                        Text(text = stringResource(id = R.string.settings_appearance_deck_mode))
                    },
                    supportingContent = {
                        Text(text = stringResource(id = R.string.settings_appearance_deck_mode_description))
                    },
                    trailingContent = {
                        Switch(
                            checked = globalAppearance.deckMode,
                            onCheckedChange = {
                                state.update(AppearanceKeys.DeckMode, it)
                            },
                        )
                    },
                )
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
                    shapes = ListItemDefaults.item(),
                )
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
                    shapes = ListItemDefaults.last(),
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                state.sampleStatus.onSuccess { sample ->
                    SegmentedListItem(
                        colors = settingsRowColors(),
                        onClick = {},
                        shapes = ListItemDefaults.first(),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        StatusItem(
                            sample,
                            modifier =
                                Modifier
                                    .background(MaterialTheme.colorScheme.surface),
                        )
                    }
                }
                SegmentedListItem(
                    colors = settingsRowColors(),
                    onClick = {
                        state.update(AppearanceKeys.FullWidthPost, !timelineAppearance.fullWidthPost)
                    },
                    shapes =
                        if (state.sampleStatus.isSuccess) {
                            ListItemDefaults.last()
                        } else {
                            ListItemDefaults.segmentedShapes2(0, 1)
                        },
                    content = {
                        Text(text = stringResource(id = R.string.settings_appearance_full_width_post))
                    },
                    supportingContent = {
                        Text(text = stringResource(id = R.string.settings_appearance_full_width_post_description))
                    },
                    trailingContent = {
                        Switch(
                            checked = timelineAppearance.fullWidthPost,
                            onCheckedChange = {
                                state.update(AppearanceKeys.FullWidthPost, it)
                            },
                        )
                    },
                )
                AnimatedVisibility(timelineAppearance.postActionStyle != PostActionStyle.Hidden) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                    ) {
                        SegmentedListItem(
                            colors = settingsRowColors(),
                            onClick = {
                                state.update(AppearanceKeys.ShowNumbers, !timelineAppearance.showNumbers)
                            },
                            shapes = ListItemDefaults.item(),
                            content = {
                                Text(text = stringResource(id = R.string.settings_appearance_show_numbers))
                            },
                            supportingContent = {
                                Text(text = stringResource(id = R.string.settings_appearance_show_numbers_description))
                            },
                            trailingContent = {
                                Switch(
                                    checked = timelineAppearance.showNumbers,
                                    onCheckedChange = {
                                        state.update(AppearanceKeys.ShowNumbers, it)
                                    },
                                )
                            },
                        )
                        SegmentedListItem(
                            colors = settingsRowColors(),
                            onClick = {
                                state.update(
                                    AppearanceKeys.PostActionFixedWidth,
                                    !timelineAppearance.postActionFixedWidth,
                                )
                            },
                            shapes = ListItemDefaults.item(),
                            content = {
                                Text(text = stringResource(id = R.string.settings_post_action_fixed_width))
                            },
                            supportingContent = {
                                Text(text = stringResource(id = R.string.settings_post_action_fixed_width_description))
                            },
                            trailingContent = {
                                Switch(
                                    checked = timelineAppearance.postActionFixedWidth,
                                    onCheckedChange = {
                                        state.update(AppearanceKeys.PostActionFixedWidth, it)
                                    },
                                )
                            },
                        )
                        SegmentedListItem(
                            colors = settingsRowColors(),
                            onClick = toPostActionLayout,
                            shapes = ListItemDefaults.last(),
                            content = {
                                Text(text = stringResource(id = R.string.settings_appearance_post_action_layout))
                            },
                            supportingContent = {
                                Text(text = stringResource(id = R.string.settings_appearance_post_action_layout_description))
                            },
                        )
                    }
                }
            }
        }
    }
}
