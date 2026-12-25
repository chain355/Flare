package dev.dimension.flare.ui.presenter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import dev.dimension.flare.data.repository.SettingsRepository
import dev.dimension.flare.di.koinInject
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.collectAsUiState
import dev.dimension.flare.ui.model.map
import kotlinx.coroutines.launch

public class ChangeLogPresenter(
    private val currentVersion: String,
) : PresenterBase<ChangeLogPresenter.State>() {
    private val repository: SettingsRepository by koinInject()

    @Composable
    override fun body(): State {
        val scope = rememberCoroutineScope()
        val appSettings by repository.appSettings.collectAsUiState()
        // 每次更新后首次启动不再弹出更新日志：启动时静默记录当前版本号即可，
        // 卡片展示入口统一关闭（保留 dismiss 接口供旧调用点兼容）。
        LaunchedEffect(currentVersion) {
            if (currentVersion.isNotBlank()) {
                repository.updateAppSettings {
                    copy(version = currentVersion)
                }
            }
        }
        val shouldShowChangeLog =
            remember(appSettings) {
                appSettings.map {
                    false
                }
            }

        return object : State {
            override val shouldShowChangeLog: UiState<Boolean> = shouldShowChangeLog

            override fun dismissChangeLog() {
                if (currentVersion.isBlank()) return
                scope.launch {
                    repository.updateAppSettings {
                        copy(version = currentVersion)
                    }
                }
            }
        }
    }

    public interface State {
        public val shouldShowChangeLog: UiState<Boolean>

        public fun dismissChangeLog()
    }
}
