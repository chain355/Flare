package dev.dimension.flare.ui.screen.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.couiMenuAnchor
import dev.dimension.flare.R
import dev.dimension.flare.common.AndroidMediaSaveLocationRepository
import dev.dimension.flare.common.MediaSaveLocationMode
import dev.dimension.flare.data.model.TimelineMediaLayout
import dev.dimension.flare.data.model.VideoAutoplay
import dev.dimension.flare.data.model.appearance.AppearanceKeys
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.CouiChoiceMenu
import dev.dimension.flare.ui.component.CouiSelectArrowIcon
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.status.StatusItem
import dev.dimension.flare.ui.model.onSuccess
import kotlinx.collections.immutable.persistentMapOf
import moe.tlaster.precompose.molecule.producePresenter
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceMediaScreen(onBack: () -> Unit) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val state by producePresenter { appearancePresenter() }
    val globalAppearance = LocalGlobalAppearance.current
    val timelineAppearance = LocalTimelineAppearance.current
    val mediaSaveLocationRepository = koinInject<AndroidMediaSaveLocationRepository>()
    val mediaSaveLocation by mediaSaveLocationRepository.state.collectAsState()
    var showMediaSaveLocationMenu by remember { mutableStateOf(false) }
    val mediaDirectoryLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree(),
            onResult = { uri ->
                uri?.let { mediaSaveLocationRepository.setCustomDirectory(it) }
            },
        )
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.settings_appearance_media_group_title))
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
                    title = stringResource(id = R.string.settings_appearance_show_media),
                    summary = stringResource(id = R.string.settings_appearance_show_media_description),
                    checked = timelineAppearance.showMedia,
                    onCheckedChange = {
                        state.update(AppearanceKeys.ShowMedia, it)
                    },
                )
                CouiSettingsDivider()
                CouiSettingsSwitchItem(
                    title = stringResource(R.string.settings_appearance_show_post_in_media_viewer),
                    summary = stringResource(R.string.settings_appearance_show_post_in_media_viewer_description),
                    checked = globalAppearance.showPostInMediaViewer,
                    onCheckedChange = { state.update(AppearanceKeys.ShowPostInMediaViewer, it) },
                )
            }

            AnimatedVisibility(timelineAppearance.showMedia) {
                CouiSettingsGroup {
                    CouiSettingsSwitchItem(
                        title = stringResource(id = R.string.settings_appearance_show_cw_img),
                        summary = stringResource(id = R.string.settings_appearance_show_cw_img_description),
                        checked = timelineAppearance.showSensitiveContent,
                        onCheckedChange = {
                            state.update(AppearanceKeys.ShowSensitiveContent, it)
                        },
                    )
                    CouiSettingsDivider()
                    CouiSettingsSwitchItem(
                        title = stringResource(id = R.string.settings_appearance_expand_content_warning),
                        summary = stringResource(id = R.string.settings_appearance_expand_content_warning_description),
                        checked = timelineAppearance.expandContentWarning,
                        onCheckedChange = {
                            state.update(AppearanceKeys.ExpandContentWarning, it)
                        },
                    )
                    CouiSettingsDivider()
                    SingleChoiceSettingsItem(
                        headline = { Text(text = stringResource(id = R.string.settings_appearance_media_layout)) },
                        supporting = { Text(text = stringResource(id = R.string.settings_appearance_media_layout_description)) },
                        items =
                            persistentMapOf(
                                TimelineMediaLayout.Auto to stringResource(id = R.string.settings_appearance_media_layout_auto),
                                TimelineMediaLayout.Grid to stringResource(id = R.string.settings_appearance_media_layout_grid),
                                TimelineMediaLayout.Carousel to stringResource(id = R.string.settings_appearance_media_layout_carousel),
                            ),
                        selected = timelineAppearance.mediaLayout,
                        onSelected = {
                            state.update(AppearanceKeys.MediaLayout, it)
                        },
                    )
                    AnimatedVisibility(timelineAppearance.mediaLayout.allowsGrid) {
                        Column {
                            CouiSettingsDivider()
                            CouiSettingsSwitchItem(
                                title = stringResource(id = R.string.settings_appearance_limit_media_grid_to_nine),
                                summary = stringResource(id = R.string.settings_appearance_limit_media_grid_to_nine_description),
                                checked = timelineAppearance.limitMediaGridToNine,
                                onCheckedChange = {
                                    state.update(
                                        AppearanceKeys.LimitMediaGridToNine,
                                        it,
                                    )
                                },
                            )
                        }
                    }
                    CouiSettingsDivider()
                    CouiSettingsSwitchItem(
                        title = stringResource(id = R.string.settings_appearance_expand_media),
                        summary = stringResource(id = R.string.settings_appearance_expand_media_description),
                        checked = timelineAppearance.expandMediaSize,
                        onCheckedChange = {
                            state.update(AppearanceKeys.ExpandMediaSize, it)
                        },
                    )
                    AnimatedVisibility(timelineAppearance.expandMediaSize) {
                        Column {
                            CouiSettingsDivider()
                            CouiSettingsSwitchItem(
                                title = stringResource(id = R.string.settings_appearance_limit_single_media_height),
                                summary = stringResource(id = R.string.settings_appearance_limit_single_media_height_description),
                                checked = timelineAppearance.limitSingleMediaHeight,
                                onCheckedChange = {
                                    state.update(AppearanceKeys.LimitSingleMediaHeight, it)
                                },
                            )
                        }
                    }
                    CouiSettingsDivider()
                    SingleChoiceSettingsItem(
                        headline = { Text(text = stringResource(id = R.string.settings_appearance_video_autoplay)) },
                        supporting = { Text(text = stringResource(id = R.string.settings_appearance_video_autoplay_description)) },
                        items =
                            persistentMapOf(
                                VideoAutoplay.WIFI to stringResource(id = R.string.settings_appearance_video_autoplay_wifi),
                                VideoAutoplay.ALWAYS to stringResource(id = R.string.settings_appearance_video_autoplay_always),
                                VideoAutoplay.NEVER to stringResource(id = R.string.settings_appearance_video_autoplay_never),
                            ),
                        selected = timelineAppearance.videoAutoplay,
                        onSelected = {
                            state.update(AppearanceKeys.VideoAutoplay, it)
                        },
                    )
                }
            }

            val mediaSaveLocationText =
                when (mediaSaveLocation.mode) {
                    MediaSaveLocationMode.DefaultDownloads -> {
                        stringResource(id = R.string.settings_media_save_location_downloads)
                    }

                    MediaSaveLocationMode.CustomDirectory -> {
                        mediaSaveLocation.displayName
                            ?: stringResource(id = R.string.settings_media_save_location_custom_folder)
                    }

                    MediaSaveLocationMode.AskEveryTime -> {
                        stringResource(id = R.string.settings_media_save_location_ask_every_time)
                    }
                }
            val saveMenuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
            val saveChoices =
                listOf(
                    "custom" to stringResource(id = R.string.settings_media_save_location_choose_folder),
                    "ask" to stringResource(id = R.string.settings_media_save_location_ask_every_time),
                    "reset" to stringResource(id = R.string.settings_media_save_location_reset_downloads),
                )
            val saveSelected =
                when (mediaSaveLocation.mode) {
                    MediaSaveLocationMode.CustomDirectory -> "custom"
                    MediaSaveLocationMode.AskEveryTime -> "ask"
                    MediaSaveLocationMode.DefaultDownloads -> "reset"
                }
            CouiSettingsGroup {
                CouiSettingsSwitchItem(
                    title = stringResource(id = R.string.settings_media_video_background_audio),
                    summary = stringResource(id = R.string.settings_media_video_background_audio_description),
                    checked = globalAppearance.videoBackgroundAudio,
                    onCheckedChange = {
                        state.update(AppearanceKeys.VideoBackgroundAudio, it)
                    },
                )
            }

            CouiSettingsGroup {
                CouiSettingsRawItem(
                    modifier = Modifier.fillMaxWidth().couiMenuAnchor(saveMenuAnchor),
                    title = { Text(text = stringResource(id = R.string.settings_media_save_location)) },
                    summary = { Text(text = stringResource(id = R.string.settings_media_save_location_description)) },
                    onClick = { saveMenuAnchor.open { showMediaSaveLocationMenu = true } },
                    trailing = {
                        Box {
                            Row(
                                modifier =
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            saveMenuAnchor.open { showMediaSaveLocationMenu = true }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = mediaSaveLocationText,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                FAIcon(
                                    imageVector = CouiSelectArrowIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(width = 12.dp, height = 20.dp),
                                )
                            }
                            CouiChoiceMenu(
                                expanded = showMediaSaveLocationMenu,
                                onDismissRequest = { showMediaSaveLocationMenu = false },
                                items = saveChoices,
                                selectedKey = saveSelected,
                                onSelect = { choice ->
                                    showMediaSaveLocationMenu = false
                                    when (choice) {
                                        "custom" -> mediaDirectoryLauncher.launch(null)
                                        "ask" -> mediaSaveLocationRepository.setAskEveryTime()
                                        else -> mediaSaveLocationRepository.setDefaultDownloads()
                                    }
                                },
                                anchor = saveMenuAnchor,
                            )
                        }
                    },
                )
            }
        }
    }
}
