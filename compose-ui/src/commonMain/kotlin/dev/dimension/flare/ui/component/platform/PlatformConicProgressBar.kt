package dev.dimension.flare.ui.component.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * COUI 锥光加载条：用于视频加载、图片加载、列表加载等场景，
 * 外观与首页下拉刷新进度条一致（锥光循环播放）。
 * 非 Android/低版本回退为普通线性进度条。
 */
@Composable
internal expect fun PlatformConicProgressBar(
    visible: Boolean,
    modifier: Modifier = Modifier,
)
