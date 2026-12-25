package dev.dimension.flare.ui.component

import android.graphics.BlendMode
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * COUI 锥光进度条（刷新指示器专用）。
 *
 * 源码移植自 COUI-Kit `com.itos.coui.progressbar`（ConicGlowProgressBar +
 * CouiConicProgressRenderer + ConicProgressMotion 的 Playing/Off 光形档案）。
 * 所引用的库版本（io.github.itoseo:coui 0.0.1-alpha20）尚未包含 progressbar 包，
 * 因此按用户要求直接复制原厂实现；刷新场景不需要 seek/拖拽交互，
 * 仅保留轨道 + 填充 + 头部高光 + RuntimeShader 锥光（Playing 光形）。
 *
 * 锥光位置完全由 [progress]（0..1）驱动；[playing] 为 true 时使用原厂 Playing 光形档案
 * （height .6 / falloff .6 / slope .2 / baseWidth .008 / alpha 1,.6），false 时光形关闭。
 * 「循环匀速」与「完成后加速推进」由宿主（RefreshContainer）驱动 progress 实现。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
public fun CouiConicRefreshBar(
    progress: Float,
    playing: Boolean,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { runCatching { CouiRefreshConeRenderer() }.getOrNull() } ?: return
    val trackHeightPx = with(LocalDensity.current) { 4.dp.toPx() }
    Canvas(modifier) {
        renderer.draw(
            canvas = drawContext.canvas.nativeCanvas,
            width = size.width,
            centerY = (size.height.toInt() / 2).toFloat(),
            trackHeightPx = trackHeightPx,
            progress = progress.coerceIn(0f, 1f),
            playing = playing,
            color = color,
            trackColor = trackColor,
        )
    }
}

/**
 * 忠实移植自 COUI-Kit `CouiConicProgressRenderer`（alpha23 progressbar 包）。
 *
 * 与旧移植版的关键差异（正是「看不到进度条前端亮光」的根因修复）：
 *  1. 新增 [highlightMatrix]：把 LinearGradient 用 setLocalMatrix 平移对齐到进度头
 *     [head - gradientWidth, head]，否则渐变恒在原点、被 CLAMP 成透明/实心白，头部亮光不可见。
 *  2. 新增 [highlightAlpha] 弹簧：Playing 时光强平滑过渡到 1（原厂 motion.highlightAlpha），
 *     Off 时归零，亮度随状态渐变而非写死 255。
 *  3. 亮光宽度用原厂 [conicHighlightFraction]（Playing = 0.2）驱动。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class CouiRefreshConeRenderer {
    private val trackPath = Path()
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlight = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightMatrix = Matrix()
    private var gradientWidth = 0f
    private var lastHighlightWidth = 0f
    // Playing 前端亮光强度弹簧（对齐原厂 ConicProgressMotion.opacity 的 response .3）。
    private var highlightAlpha = 0f
    private val cone = RuntimeShader(ConicProgressShader)
    private val light = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = cone
        blendMode = BlendMode.SCREEN
    }

    fun draw(
        canvas: android.graphics.Canvas,
        width: Float,
        centerY: Float,
        trackHeightPx: Float,
        progress: Float,
        playing: Boolean,
        color: Color,
        trackColor: Color,
    ) {
        if (width <= 0f || trackHeightPx <= 0f) return
        val radius = trackHeightPx / 2f
        val top = centerY - radius
        val bottom = centerY + radius
        fill.color = trackColor.toArgb()
        canvas.drawRoundRect(0f, top, width, bottom, radius, radius, fill)

        // 原厂 highlightAlpha 弹簧：Playing→1，Off→0，逐帧逼近（response≈0.3）。
        val targetAlpha = if (playing) 1f else 0f
        highlightAlpha += (targetAlpha - highlightAlpha) * 0.18f
        if (kotlin.math.abs(targetAlpha - highlightAlpha) < 0.01f) highlightAlpha = targetAlpha

        val currentHighlightWidth = width * conicHighlightFraction(progress, playing)
        if (currentHighlightWidth > 0f) lastHighlightWidth = currentHighlightWidth
        val head = width * progress
        val saved = canvas.save()
        try {
            if (head > 0f) {
                trackPath.rewind()
                trackPath.addRoundRect(0f, top, width, bottom, radius, radius, Path.Direction.CW)
                val clip = canvas.save()
                canvas.clipPath(trackPath)
                val argb = color.toArgb()
                fill.color = argb
                canvas.drawRoundRect(0f, top, head, bottom, radius, radius, fill)
                val alpha = (highlightAlpha * 255f).toInt().coerceIn(0, 255)
                if (alpha > 0 && lastHighlightWidth > 0f) {
                    if (gradientWidth != lastHighlightWidth) {
                        gradientWidth = lastHighlightWidth
                        highlight.shader =
                            LinearGradient(
                                0f, 0f, gradientWidth, 0f, 0x00FFFFFF, -1, Shader.TileMode.CLAMP,
                            )
                    }
                    // 关键：平移渐变到进度头前方，前端亮光才可见。
                    val left = head - gradientWidth
                    highlightMatrix.setTranslate(left, 0f)
                    highlight.shader?.setLocalMatrix(highlightMatrix)
                    highlight.alpha = alpha
                    canvas.drawRoundRect(left, top, head, bottom, radius, radius, highlight)
                }
                canvas.restoreToCount(clip)
            }
            if (playing) {
                drawCone(canvas, width, centerY, progress, color.toArgb())
            }
        } finally {
            canvas.restoreToCount(saved)
        }
    }

    private fun drawCone(
        canvas: android.graphics.Canvas,
        width: Float,
        centerY: Float,
        progress: Float,
        argb: Int,
    ) {
        val lightHeight = LightHeight
        val pad = LightPadding
        val modulation = conicLightModulation(progress)
        cone.setFloatUniform("origin", width * progress + pad, lightHeight / 2f)
        cone.setFloatUniform(
            "tint", ((argb shr 16) and 255) * .003921f,
            ((argb shr 8) and 255) * .003921f, (argb and 255) * .003921f,
        )
        // Playing 光形档案（ConicProgressMotion.Mode.Playing）：height .6 / falloff .6 /
        // slope .2 / baseWidth .008，强度 alpha1=1f、alpha2=.6f。
        cone.setFloatUniform("shape", 0.6f * modulation, 0.6f * modulation, 0.2f, 0.008f)
        cone.setFloatUniform("strength", 1f, 0.6f)
        cone.setFloatUniform("spotRadius", SpotRadius)
        canvas.translate(-pad, centerY - lightHeight / 2f)
        canvas.drawRect(0f, 0f, width + pad * 2f, lightHeight, light)
    }

    private fun Color.toArgb(): Int =
        android.graphics.Color.argb(
            (alpha * 255f).toInt().coerceIn(0, 255),
            (red * 255f).toInt().coerceIn(0, 255),
            (green * 255f).toInt().coerceIn(0, 255),
            (blue * 255f).toInt().coerceIn(0, 255),
        )

    private companion object {
        const val LightHeight = 450f
        const val LightPadding = 300f
        const val SpotRadius = 500f
    }
}

/** 原厂 conicHighlightFraction：Playing 前端亮光宽度比例 0.2，Off 为 0。 */
private fun conicHighlightFraction(progress: Float, playing: Boolean): Float =
    if (playing && progress > 0f) 0.2f else 0f

/** 原厂 conicLightModulation：位置低于 0.2 时按贝塞尔曲线调制光强。 */
private fun conicLightModulation(position: Float): Float {
    val threshold = 0.2f
    if (position > threshold) return 1f
    val x = (position / (threshold + .01f)).coerceIn(0f, 1f)
    var t = .5f
    repeat(8) {
        val error = (3f - 2f * t) * t * t - x
        val derivative = abs((6f - 6f * t) * t).coerceAtLeast(.000001f)
        t = (t - error / derivative).coerceIn(0f, 1f)
    }
    return (3f - 2f * t) * t * t
}

// 原厂锥光 RuntimeShader（两束同色锥光共用空间衰减，预乘约束保留）。
private const val ConicProgressShader = """
    uniform float2 origin;
    uniform float3 tint;
    uniform float4 shape;
    uniform float2 strength;
    uniform float spotRadius;

    half4 main(float2 pixel) {
        float2 offset = pixel - origin;
        if (offset.x >= 0.0 || shape.y <= 0.0) return half4(0.0);
        float trailDistance = -offset.x;
        float vertical = abs(offset.y);
        float coneWidth = shape.w * spotRadius + shape.z * trailDistance;
        float span = spotRadius * shape.x;
        float radial = vertical / (coneWidth + 0.0001);
        float falloff = 1.0 - pow(clamp(trailDistance / (span + 0.0001), 0.0, 1.0), shape.y);
        falloff *= exp(-3.0 * (trailDistance - span) / spotRadius * step(span, trailDistance));
        float intensity = (1.0 - smoothstep(0.0, 2.0 * spotRadius, vertical - coneWidth))
            * exp(-radial * radial) * falloff * exp(-2.0 * trailDistance / spotRadius)
            * smoothstep(0.0, 0.03 * spotRadius, trailDistance);
        float2 alphas = intensity * strength;
        float alpha = alphas.x * (1.0 - alphas.y) + alphas.y;
        float3 single = tint * intensity;
        float dominance = abs(alphas.x - alphas.y) / max(alpha, 0.000001);
        float3 rgb = clamp(mix(min(float3(1.0), single + single), single, dominance), 0.0, 1.0);
        float brightest = max(rgb.r, max(rgb.g, rgb.b));
        return half4(rgb, clamp(max(alpha, brightest), 0.0, 1.0));
    }
"""
