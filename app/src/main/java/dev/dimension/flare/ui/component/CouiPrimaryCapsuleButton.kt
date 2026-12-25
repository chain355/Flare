package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import android.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.effect.CouiContour
import com.itos.coui.effect.CouiContourStyle
import com.itos.coui.effect.CouiFloatingMaterial
import com.itos.coui.effect.CouiFloatingRenderer
import com.itos.coui.effect.CouiFloatingShadow
import com.itos.coui.effect.CouiFloatingSurface
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.couiFloatingSurface
import com.itos.coui.effect.rememberCouiSpotlight
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.theme.CouiTheme

/** 浮层（如 ModalBottomSheet）内可关闭实时模糊材质，避免 graphics layer 被裁剪后内容空白。 */
public val LocalCouiCapsuleBlurEnabled = compositionLocalOf { true }

/** 浮层内可关闭按钮的纵向拖拽消费，交还 ModalBottomSheet，避免拖拽松手后内容回弹。 */
public val LocalCouiCapsuleConsumeDragEnabled = compositionLocalOf { true }

/**
 * COUI 确认弹窗「确认」键同款胶囊按钮：主题色填色 + 白字 + 按钮轮廓光 +
 * 跟手 spotlight + touch/press 形变。API 34+ 用 COUI 17 原厂
 * floating surface 材质，给主题色/次级按钮补上实时背景模糊；低版本保持实色。
 */
@Composable
public fun CouiPrimaryCapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Color = MaterialTheme.colorScheme.primary,
    /** true = COUI 确认弹窗「取消」键的次级玻璃样式（半透明表面底 + onSurface 文字）。 */
    secondary: Boolean = false,
    /** 覆盖底色的场景（如浮层按钮只保留模糊材质，不额外铺色）。 */
    containerColor: Color? = null,
    /** 由外层统一承载按压/跟手形变时置 false，避免内外双重缩放。 */
    motionEnabled: Boolean = true,
    /** 浮层内可强制关闭实时模糊，回退到实色胶囊。 */
    materialEnabled: Boolean = true,
    /** 浮层内可关闭纵向拖拽消费，避免和 ModalBottomSheet 抢手势。 */
    consumeVerticalDrag: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val contentTint =
        if (secondary) MaterialTheme.colorScheme.onSurface else Color.White
    val resolvedContentTint =
        if (enabled) {
            contentTint
        } else {
            contentTint.copy(alpha = if (isDark) 0.38f else 0.32f)
        }
    val fillColor =
        containerColor ?: if (secondary) {
            if (isDark) Color(0x1AFFFFFF) else Color(0x14000000)
        } else {
            accent
        }
    val resolvedFillColor =
        if (enabled) fillColor else fillColor.copy(alpha = fillColor.alpha * 0.55f)
    val blurAllowed = LocalCouiCapsuleBlurEnabled.current
    val dragAllowed = LocalCouiCapsuleConsumeDragEnabled.current && consumeVerticalDrag
    val useMaterial =
        CouiRuntime.enabled &&
            // materialEnabled=false 必须真正回退实色胶囊；之前漏了这个条件，
            // 分享面板里仍走 material 分支，被 sheet 裁剪后只剩空白胶囊。
            materialEnabled &&
            blurAllowed &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            containerColor == null
    val material =
        if (useMaterial) {
            capsuleMaterial(secondary, isDark, enabled, accent)
        } else {
            null
        }
    if (material != null) {
        // 独立兄弟采样源：避免按钮在正文 couiBackdrop 录制期间自采样递归。
        SafeCouiChildSurface(modifier = modifier) { safeBackdrop ->
            CapsuleButtonContent(
                modifier = Modifier,
                material = material,
                backdrop = safeBackdrop,
                fillColor = resolvedFillColor,
                contentTint = resolvedContentTint,
                enabled = enabled,
                isDark = isDark,
                motionEnabled = motionEnabled,
                consumeVerticalDrag = dragAllowed,
                onClick = onClick,
                content = content,
            )
        }
    } else {
        CapsuleButtonContent(
            modifier = modifier,
            material = null,
            backdrop = null,
            fillColor = resolvedFillColor,
            contentTint = resolvedContentTint,
            enabled = enabled,
            isDark = isDark,
            motionEnabled = motionEnabled,
            consumeVerticalDrag = dragAllowed,
            onClick = onClick,
            content = content,
        )
    }
}

@Composable
private fun capsuleMaterial(
    secondary: Boolean,
    dark: Boolean,
    enabled: Boolean,
    accent: Color,
): CouiFloatingMaterial =
    if (secondary) {
        CouiFloatingMaterial(
            firstColor = Color(if (dark) 0x33FFFFFF else 0xCCFFFFFF),
            firstBlendMode = BlendMode.SRC_OVER,
            secondColor = Color(0x00FFFFFF),
            secondBlendMode = BlendMode.SRC_OVER,
            edgeAlpha = if (enabled) 0.5f else 0.15f,
            innerGlowAlpha = if (dark) (if (enabled) 0.05f else 0.015f) else (if (enabled) 0.1f else 0.03f),
            blurRadius = 25f,
            strokeType = 1,
            // 次级胶囊的染色同样跟随系统主题色（monet），不再用 COUI 固定强调色。
            themeTint = MaterialTheme.colorScheme.primary,
            edgeWidthDp = 2.8f,
            innerGlowScale = 1f,
        )
    } else {
        CouiFloatingMaterial(
            firstColor =
                if (enabled) {
                    accent.copy(alpha = accent.alpha * (if (dark) 230f else 229f) / 255f)
                } else {
                    accent.copy(alpha = accent.alpha * 0.3f)
                },
            firstBlendMode = BlendMode.SRC_OVER,
            secondColor = if (enabled && !dark) Color(0x00FFFFFF) else Color(0x19FFFFFF),
            secondBlendMode = BlendMode.OVERLAY,
            edgeAlpha = if (dark) (if (enabled) 0.26f else 0.18f) else (if (enabled) 0.3f else 0.12f),
            innerGlowAlpha = if (dark) (if (enabled) 0.08f else 0.024f) else (if (enabled) 0.1f else 0.03f),
            blurRadius = 10f,
            strokeType = 1,
            themeTint = Color.Transparent,
            edgeWidthDp = 2.8f,
            innerGlowScale = if (dark) 0.8f else 1f,
        )
    }

@Composable
private fun CapsuleButtonContent(
    modifier: Modifier,
    material: CouiFloatingMaterial?,
    backdrop: CouiBackdrop?,
    fillColor: Color,
    contentTint: Color,
    enabled: Boolean,
    isDark: Boolean,
    motionEnabled: Boolean,
    consumeVerticalDrag: Boolean,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val motion = rememberCouiTouchMotion(enabled)
    val press = rememberCouiPressMotion()
    val (lightInput, drawLight) =
        rememberCouiSpotlight(
            interactive = enabled,
            dark = isDark,
            preset = SpotlightPreset.OpaqueMedium1,
            cancelOnConsumedMove = true,
        )
    val glowEnabled = LocalCouiContourGlowEnabled.current
    val contour =
        remember(glowEnabled, isDark, enabled) {
            if (glowEnabled && Build.VERSION.SDK_INT >= 33) {
                CouiContour(floating = false, style = CouiContourStyle.Button)
            } else {
                null
            }
        }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    val renderer = remember { if (material != null) CouiFloatingRenderer.standalone() else null }
    val contentLayer = rememberGraphicsLayer()
    var bounds by remember { mutableStateOf(IntSize.Zero) }
    val shadow =
        remember {
            CouiFloatingShadow(0f, Color.Transparent, 0f, 0f, 0f, Color.Transparent, Rect.Zero, 0f)
        }
    val baseModifier =
        modifier
            .heightIn(min = 40.dp)
            .defaultMinSize(minHeight = 40.dp)
            .onSizeChanged { bounds = it }
            .let {
                if (motionEnabled) {
                    it.graphicsLayer {
                        scaleX = motion.scaleX.value + press.scale.value - 1f
                        scaleY = motion.scaleY.value + press.scale.value - 1f
                        translationX = motion.translationX.value
                        translationY = motion.translationY.value
                    }
                        .couiTouchMotion(motion, enabled)
                        .couiPressMotion(press, enabled)
                } else {
                    it
                }
            }
            .then(lightInput)
            .then(
                if (material != null && backdrop != null) {
                    Modifier.couiFloatingSurface(
                        backdrop = backdrop,
                        renderer = renderer!!,
                        material = material,
                        shadow = shadow,
                        shape = CouiCapsuleShape,
                        contentLayer = contentLayer,
                        contourGlowEnabled = glowEnabled,
                        foregroundComposition = false,
                    ) {
                        CouiFloatingSurface(
                            bounds =
                                Rect(
                                    Offset(motion.translationX.value, motion.translationY.value),
                                    Size(bounds.width.toFloat(), bounds.height.toFloat()),
                                ),
                            scaleX = motion.scaleX.value + press.scale.value - 1f,
                            scaleY = motion.scaleY.value + press.scale.value - 1f,
                            cornerWeight = if (bounds.width == bounds.height) 2f else 1f,
                        )
                    }
                } else {
                    Modifier
                        .clip(CouiCapsuleShape)
                        .drawWithContent {
                            drawRect(fillColor)
                            // 第 3 项：浮层内关闭实时采样后，补回 COUI 凝光的内高光与内描边。
                            // 顶部受光渐层 + 胶囊内缘 1.5dp 亮边，不依赖 backdrop，轮廓光与凝光都保留。
                            drawRect(
                                brush =
                                    Brush.verticalGradient(
                                        0f to Color.White.copy(alpha = if (isDark) 0.26f else 0.32f),
                                        0.52f to Color.Transparent,
                                        1f to Color.White.copy(alpha = if (isDark) 0.06f else 0.1f),
                                    ),
                            )
                            // 左上受光斑：凝光材质的高光核心，浮层里没有实时采样时也能看见。
                            drawRect(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                Color.White.copy(alpha = if (isDark) 0.3f else 0.36f),
                                                Color.Transparent,
                                            ),
                                        center = Offset(size.width * 0.26f, size.height * 0.06f),
                                        radius = size.width * 0.72f,
                                    ),
                            )
                            if (size.width > 4f && size.height > 4f) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = if (isDark) 0.18f else 0.26f),
                                    topLeft = Offset(1f, 1f),
                                    size = Size(size.width - 2f, size.height - 2f),
                                    cornerRadius = CornerRadius(size.height / 2f),
                                    style = Stroke(width = 1.5f * density),
                                )
                            }
                            if (contour != null) {
                                paint.shader =
                                    contour.shader(
                                        size,
                                        density,
                                        size.minDimension / 2f,
                                        1f,
                                        Color.Transparent,
                                        0.1f,
                                        if (isDark) {
                                            if (enabled) 0.25f else 0.05f
                                        } else {
                                            0.3f
                                        },
                                        1f,
                                        2.5f * density,
                                    )
                                drawIntoCanvas {
                                    it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, paint)
                                }
                            }
                            drawContent()
                        }
                },
            )
            .couiButtonFeedback(isDark, source, enabled, pressFeedback = true)
            .pointerInput(enabled, consumeVerticalDrag) {
                if (consumeVerticalDrag) {
                    detectVerticalDragGestures { change, _ -> change.consume() }
                }
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
    if (material != null) {
        Box(modifier = baseModifier) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides contentTint) {
                    content()
                }
            }
            if (drawLight != null) {
                // 跟手光在材质之上，透明度与按压形变由 COUI 原生参数控制。
                Box(
                    modifier =
                        Modifier
                            .matchParentSize()
                            .drawWithContent { drawLight(this) },
                )
            }
        }
    } else {
        Row(
            modifier = baseModifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentTint) {
                content()
            }
        }
    }
}
