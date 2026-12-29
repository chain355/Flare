package dev.dimension.flare.ui.screen.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.CircleInfo
import compose.icons.fontawesomeicons.solid.CircleUser
import compose.icons.fontawesomeicons.solid.Database
import compose.icons.fontawesomeicons.solid.Filter
import compose.icons.fontawesomeicons.solid.Gear
import compose.icons.fontawesomeicons.solid.Globe
import compose.icons.fontawesomeicons.solid.Language
import compose.icons.fontawesomeicons.solid.Newspaper
import compose.icons.fontawesomeicons.solid.Palette
import compose.icons.fontawesomeicons.solid.PhotoFilm
import compose.icons.fontawesomeicons.solid.PuzzlePiece
import compose.icons.fontawesomeicons.solid.Robot
import compose.icons.fontawesomeicons.solid.Sliders
import compose.icons.fontawesomeicons.solid.TableList
import dev.dimension.flare.BuildConfig
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.ThemeIconData
import dev.dimension.flare.ui.component.ThemedIcon

@Composable
internal fun SettingsDetailPlaceholder(modifier: Modifier = Modifier) {
    FlareScaffold(
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(it),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.spacedBy(
                    8.dp,
                    alignment = Alignment.CenterVertically,
                ),
        ) {
            FAIcon(
                FontAwesomeIcons.Solid.Gear,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    toAccounts: () -> Unit,
    toProxy: () -> Unit,
    toPlugins: () -> Unit,
    toAppearanceTheme: () -> Unit,
    toAppearanceLayout: () -> Unit,
    toAppearanceDisplay: () -> Unit,
    toAppearanceMedia: () -> Unit,
    toBehavior: () -> Unit,
    toStorage: () -> Unit,
    toAbout: () -> Unit,
    toColorSpace: () -> Unit,
    toLocalFilter: () -> Unit,
    toAiConfig: () -> Unit,
    toTranslationConfig: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    // 日志导出的快捷手势已迁移到「长按首页头像」。
                    Text(text = stringResource(id = R.string.settings_title))
                },
                scrollBehavior = topAppBarScrollBehavior,
                navigationIcon = {
                    BackButton(onBack)
                },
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
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CouiSettingsGroup {
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_accounts_title),
                    summary = stringResource(id = R.string.settings_accounts_subtitle),
                    onClick = toAccounts,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.CircleUser,
                            contentDescription = null,
                            color = ThemeIconData.Color.ImperialMagenta,
                        )
                    },
                )
            }

            CouiSettingsGroup {
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_appearance_theme_group_title),
                    summary = stringResource(id = R.string.settings_appearance_theme_group_subtitle),
                    onClick = toAppearanceTheme,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Palette,
                            contentDescription = stringResource(id = R.string.settings_appearance_theme_group_title),
                            color = ThemeIconData.Color.RoyalPurple,
                        )
                    },
                )
                CouiSettingsDivider()
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_appearance_layout_group_title),
                    summary = stringResource(id = R.string.settings_appearance_layout_group_subtitle),
                    onClick = toAppearanceLayout,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.TableList,
                            contentDescription = stringResource(id = R.string.settings_appearance_layout_group_title),
                            color = ThemeIconData.Color.SapphireBlue,
                        )
                    },
                )
                CouiSettingsDivider()
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_appearance_display_group_title),
                    summary = stringResource(id = R.string.settings_appearance_display_group_subtitle),
                    onClick = toAppearanceDisplay,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Newspaper,
                            contentDescription = stringResource(id = R.string.settings_appearance_display_group_title),
                            color = ThemeIconData.Color.ForestGreen,
                        )
                    },
                )
                CouiSettingsDivider()
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_appearance_media_group_title),
                    summary = stringResource(id = R.string.settings_appearance_media_group_subtitle),
                    onClick = toAppearanceMedia,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.PhotoFilm,
                            contentDescription = stringResource(id = R.string.settings_appearance_media_group_title),
                            color = ThemeIconData.Color.BurntUmber,
                        )
                    },
                )
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    CouiSettingsDivider()
                    CouiSettingsItem(
                        title = stringResource(id = R.string.settings_language_title),
                        summary = stringResource(id = R.string.settings_language_description),
                        onClick = {
                            try {
                                val intent =
                                    Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                        data = "package:${BuildConfig.APPLICATION_ID}".toUri()
                                    }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        },
                        icon = {
                            ThemedIcon(
                                imageVector = FontAwesomeIcons.Solid.Language,
                                contentDescription = stringResource(id = R.string.settings_language_title),
                                color = ThemeIconData.Color.SapphireBlue,
                            )
                        },
                    )
                }
            }

            CouiSettingsGroup {
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_behavior_title),
                    summary = stringResource(id = R.string.settings_behavior_description),
                    onClick = toBehavior,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Sliders,
                            contentDescription = stringResource(id = R.string.settings_behavior_title),
                            color = ThemeIconData.Color.SapphireBlue,
                        )
                    },
                )
            }

            CouiSettingsGroup {
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_local_filter_title),
                    summary = stringResource(id = R.string.settings_local_filter_description),
                    onClick = toLocalFilter,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Filter,
                            contentDescription = stringResource(id = R.string.settings_local_filter_title),
                            color = ThemeIconData.Color.BurntUmber,
                        )
                    },
                )
                CouiSettingsDivider()
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_storage_title),
                    summary = stringResource(id = R.string.settings_storage_subtitle),
                    onClick = toStorage,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Database,
                            contentDescription = stringResource(id = R.string.settings_storage_title),
                            color = ThemeIconData.Color.DarkAmber,
                        )
                    },
                )
            }

            CouiSettingsGroup {
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_ai_config_title),
                    summary = stringResource(id = R.string.settings_ai_config_description),
                    onClick = toAiConfig,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Robot,
                            contentDescription = stringResource(id = R.string.settings_ai_config_title),
                            color = ThemeIconData.Color.ForestGreen,
                        )
                    },
                )
                CouiSettingsDivider()
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_translation_title),
                    summary = stringResource(id = R.string.settings_translation_description),
                    onClick = toTranslationConfig,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Language,
                            contentDescription = stringResource(id = R.string.settings_translation_title),
                            color = ThemeIconData.Color.SapphireBlue,
                        )
                    },
                )
                CouiSettingsDivider()
                CouiSettingsItem(
                    title = stringResource(R.string.proxy_title),
                    summary = stringResource(R.string.proxy_settings_subtitle),
                    onClick = toProxy,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Globe,
                            contentDescription = null,
                            color = ThemeIconData.Color.SapphireBlue,
                        )
                    },
                )
                CouiSettingsDivider()
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_plugins_title),
                    summary = stringResource(id = R.string.settings_plugins_subtitle),
                    onClick = toPlugins,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.PuzzlePiece,
                            contentDescription = null,
                            color = ThemeIconData.Color.ForestGreen,
                        )
                    },
                )
            }

            CouiSettingsGroup {
                CouiSettingsItem(
                    title = stringResource(id = R.string.settings_about_title),
                    summary = stringResource(id = R.string.settings_about_subtitle),
                    onClick = toAbout,
                    icon = {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.CircleInfo,
                            contentDescription = stringResource(id = R.string.settings_about_title),
                            color = ThemeIconData.Color.CharcoalGrey,
                        )
                    },
                )
            }
        }
    }
}
