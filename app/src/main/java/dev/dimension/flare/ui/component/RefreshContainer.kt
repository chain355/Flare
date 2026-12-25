package dev.dimension.flare.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefreshContainer(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    indicatorPadding: PaddingValues = PaddingValues(0.dp),
) {
    // 顶栏下方刷新指示器车道高度：锥光条（28dp）+ 呼吸空隙。
    val IndicatorLaneHeight = 20.dp
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val refreshState = rememberPullToRefreshState()
    // workaround for https://issuetracker.google.com/issues/248274004
    SideEffect {
        if (!isRefreshing && refreshState.distanceFraction == 1f) {
            scope.launch {
                refreshState.animateToHidden()
            }
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { refreshState.distanceFraction }
            .map { it >= 1f }
            .distinctUntilChanged()
            .drop(1) // drop initial value
            .collect {
                hapticFeedback.performHapticFeedback(
                    HapticFeedbackType.GestureThresholdActivate,
                )
            }
    }
    // 刷新动画颜色跟随系统主题色（Material You 动态取色），而非固定的 COUI 蓝。
    val accent = MaterialTheme.colorScheme.primary
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = refreshState,
        contentAlignment = contentAlignment,
        content = {
            // 顶栏下方统一预留刷新指示器车道：内容从车道下方开始，
            // 下拉刷新/刷新中的锥光条不再与首张卡片重叠（各级页面统一生效）。
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = IndicatorLaneHeight),
            ) {
                content()
            }
        },
        indicator = {
            if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
            ) {
                // COUI 锥光进度条：横贯顶栏下方，刷新中循环匀速播放，
                // 刷新完成后加速推进到底并结束（第 1 项需求）。
                CouiConicRefreshIndicator(
                    isRefreshing = isRefreshing,
                    pullFraction = refreshState.distanceFraction,
                    accent = accent,
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(indicatorPadding),
                )
            } else {
                // 非 COUI 回退：强调色环形进度，随下拉进度平滑显现。
                val alpha by
                    animateFloatAsState(
                        targetValue = if (isRefreshing || refreshState.distanceFraction > 0f) 1f else 0f,
                        animationSpec = tween(180),
                        label = "refreshIndicatorAlpha",
                    )
                if (alpha > 0.01f) {
                    CircularProgressIndicator(
                        progress = {
                            if (isRefreshing) {
                                (refreshState.distanceFraction * 0.85f + 0.15f).coerceIn(0f, 1f)
                            } else {
                                refreshState.distanceFraction.coerceIn(0f, 1f)
                            }
                        },
                        modifier =
                            Modifier
                                .align(Alignment.TopCenter)
                                .padding(indicatorPadding)
                                .size(28.dp)
                                .graphicsLayer { this.alpha = alpha },
                        color = accent,
                        trackColor = accent.copy(alpha = 0.18f),
                        strokeWidth = 3.dp,
                    )
                }
            }
        },
    )
}

/**
 * COUI 锥光刷新指示器。
 *
 * 库 `ConicGlowProgressBar` 的锥光位置完全由 [progress] 参数驱动（`playing` 只控制光形与强度），
 * 「循环匀速播放」由宿主用 InfiniteTransition 匀速推进 progress 实现；刷新结束时切换为
 * 一次性加速推进（0→1，CubicBezier(0.3,0,0.7,1)）到底后隐藏，与原厂「完成后收尾」观感一致。
 * 下拉未释放时 progress 跟随手指距离。
 */
@androidx.annotation.RequiresApi(33)
@Composable
private fun CouiConicRefreshIndicator(
    isRefreshing: Boolean,
    pullFraction: Float,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    // 循环匀速：0→1 线性往复（Restart），刷新期间持续播放。
    val loop = rememberInfiniteTransition(label = "couiRefreshConicLoop")
    val loopProgress by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                // 播放速度降至原先的 0.6 倍：时长按 1100 / 0.6 放宽。
                animation = tween(durationMillis = 1834, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "couiRefreshConicLoopProgress",
    )
    // 完成阶段：从刷新态退出时加速推进到底，动画期间保持组合以播完收尾。
    var finishing by remember { mutableStateOf(false) }
    val finishProgress = remember { Animatable(0f) }
    var wasRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            wasRefreshing = true
            finishing = false
            finishProgress.snapTo(0f)
        } else if (wasRefreshing) {
            wasRefreshing = false
            finishing = true
            finishProgress.snapTo(0f)
            finishProgress.animateTo(
                1f,
                // 0.6 倍速：450 / 0.6 = 750ms。
                tween(durationMillis = 750, easing = CubicBezierEasing(0.3f, 0f, 0.7f, 1f)),
            )
            finishing = false
        }
    }
    val visible = isRefreshing || finishing || pullFraction > 0.02f
    if (!visible) return
    val progress =
        when {
            isRefreshing -> loopProgress.coerceAtLeast(0.02f)
            finishing -> finishProgress.value
            else -> pullFraction.coerceIn(0f, 1f)
        }
    val playing = isRefreshing || finishing || pullFraction > 0.02f
    Box(modifier) {
        CouiConicRefreshBar(
            progress = progress,
            playing = playing,
            color = accent,
            trackColor = accent.copy(alpha = 0.18f),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(28.dp),
        )
    }
}
