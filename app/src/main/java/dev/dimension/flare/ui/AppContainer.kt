package dev.dimension.flare.ui

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import dev.dimension.flare.R
import dev.dimension.flare.data.datastore.model.AppSettings
import dev.dimension.flare.data.model.appearance.GlobalAppearance
import dev.dimension.flare.data.model.appearance.TimelineAppearance
import dev.dimension.flare.feature.plugin.management.ProvidePluginTextResolverV1
import dev.dimension.flare.ui.common.AppUriHandler
import dev.dimension.flare.ui.common.BindAmberSignerLauncher
import dev.dimension.flare.ui.component.LocalAppSettings
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalPostLineSpacing
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.model.takeSuccessOr
import dev.dimension.flare.ui.presenter.EnvironmentSettingsPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.screen.home.HomeScreen
import dev.dimension.flare.ui.screen.serviceselect.ProvideAndroidSessionChallengeHost
import dev.dimension.flare.ui.theme.FlareTheme
import moe.tlaster.precompose.molecule.producePresenter

@Composable
fun AppContainer(afterInit: () -> Unit) {
    ProvidePluginTextResolverV1 {
        FlareApp {
            FlareTheme {
                dev.dimension.flare.ui.component.status.ProvideAndroidTimelineMediaActions {
                    HomeScreen(
                        afterInit = afterInit,
                    )
                }
            }
        }
    }
}

@Composable
fun FlareApp(content: @Composable () -> Unit) {
    BindAmberSignerLauncher()
    val state by producePresenter("env") {
        remember { EnvironmentSettingsPresenter() }.invoke()
    }
    val globalAppearance = state.globalAppearance.takeSuccessOr(GlobalAppearance.Default)
    val timelineAppearance = state.timelineAppearance.takeSuccessOr(TimelineAppearance.Default)
    val originalUriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val uriHandler =
        remember(context, originalUriHandler, globalAppearance.inAppBrowser) {
            AppUriHandler(context, originalUriHandler, globalAppearance.inAppBrowser) {
                Toast.makeText(context, R.string.unable_to_open_link, Toast.LENGTH_SHORT).show()
            }
        }

    val appSettings = state.appSettings.takeSuccessOr(AppSettings(""))
    CompositionLocalProvider(
        LocalAppSettings provides appSettings,
        LocalUriHandler provides uriHandler,
        LocalGlobalAppearance provides globalAppearance,
        LocalPostLineSpacing provides globalAppearance.postLineSpacing,
        LocalTimelineAppearance provides
            remember(globalAppearance, timelineAppearance, appSettings.translateConfig, appSettings.aiConfig) {
                timelineAppearance.copy(
                    aiConfig =
                        TimelineAppearance.AiConfig(
                            translation = true,
                            tldr = appSettings.aiConfig.tldr,
                            agent = appSettings.aiConfig.isAgentEnabled,
                            showOriginalWithTranslation =
                                appSettings.translateConfig.showOriginalWithTranslation,
                        ),
                )
            },
        content = {
            // 窗口级菜单采样源：COUI 17.0.2 的 Menu 材质从 LocalCouiMenuBackdrop 取景。
            // 根节点统一提供后，所有页面/弹层内的菜单都能启用原生毛玻璃材质。
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && dev.dimension.flare.ui.component.CouiRuntime.enabled) {
                com.itos.coui.menu.ProvideCouiMenuBackdrop(isolateContent = true) { backdropModifier ->
                    Box(modifier = backdropModifier.fillMaxSize()) {
                        ProvideAndroidSessionChallengeHost(content = content)
                    }
                }
            } else {
                ProvideAndroidSessionChallengeHost(content = content)
            }
        },
    )
}
