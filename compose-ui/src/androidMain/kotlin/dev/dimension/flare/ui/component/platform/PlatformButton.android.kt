package dev.dimension.flare.ui.component.platform

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.itos.coui.effect.CouiContour
import com.itos.coui.effect.CouiContourStyle
import com.itos.coui.effect.LocalCouiContourGlowEnabled
import com.itos.coui.effect.SpotlightPreset
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.effect.rememberCouiSpotlight
import com.itos.coui.motion.couiPressMotion
import com.itos.coui.motion.couiTouchMotion
import com.itos.coui.motion.rememberCouiPressMotion
import com.itos.coui.motion.rememberCouiTouchMotion
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.couiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.backdrop.rememberCouiBackdrop
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import dev.dimension.flare.ui.component.LocalFlareBackdrop

/** COUI 凝光主题强调色（日间/夜间）。 */
@Composable
internal fun couiAccentColor(): Color =
    if (com.itos.coui.theme.LocalCouiDarkTheme.current == true) {
        com.itos.coui.theme.CouiColor.Night.BLUE
    } else {
        com.itos.coui.theme.CouiColor.Day.BLUE
    }

@Composable
internal actual fun PlatformButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    // 第 3 项：舍弃 Material You 按钮，统一换成 COUI 胶囊（chiptab 同款：胶囊 + 半透明底 + 细描边）。
    androidx.compose.foundation.layout.Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(CouiCapsuleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CouiCapsuleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

@Composable
internal actual fun PlatformTextButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    androidx.compose.material3.TextButton(
        onClick = onClick,
        modifier = modifier,
        content = content,
        enabled = enabled,
    )
}

/**
 * COUI 确认弹窗「确认」键同款胶囊按钮（第 5 项）：
 * accent 填色 + 白字 + 按钮轮廓光（CouiContour）+ 跟手 spotlight + touch/press 形变。
 * accent 跟随系统主题色（Material You primary），不使用 COUI 默认蓝。
 * 复刻自库 com.itos.coui.dialog.DialogButton（internal，按 Primary 风格等价实现）。
 */
@Composable
internal actual fun PlatformFilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val accent = MaterialTheme.colorScheme.primary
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
            if (glowEnabled && android.os.Build.VERSION.SDK_INT >= 33) {
                CouiContour(floating = false, style = CouiContourStyle.Button)
            } else {
                null
            }
        }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    // 说明：按钮不再对页面正文 backdrop 做实时采样。
    // 正文内的控件采样同一个 backdrop 会在 layer 录制期间重入 drawLayer（native 栈溢出，
    // 表现为点关注/仓库按钮闪退，日志无 Java 栈）。模糊材质改用独立采样源后再启用。
    androidx.compose.foundation.layout.Row(
        modifier
            .heightIn(min = 40.dp)
            .graphicsLayer {
                scaleX = motion.scaleX.value + press.scale.value - 1f
                scaleY = motion.scaleY.value + press.scale.value - 1f
                translationX = motion.translationX.value
                translationY = motion.translationY.value
            }
            .couiTouchMotion(motion, enabled)
            .couiPressMotion(press, enabled)
            .then(lightInput)
            .clip(CouiCapsuleShape)
            .drawWithContent {
                drawRect(accent)
                // 主按钮轮廓光：参数对齐 DialogButton primary 分支。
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
                drawLight?.invoke(this)
            }
            .couiButtonFeedback(isDark, source, enabled, pressFeedback = true)
            // 第 7 项：按钮上的纵向拖动必须被自身消费，避免传给外层 RefreshContainer
            // 触发下拉刷新/关注动画（个人主页拖关注按钮误触关注动画即此因）。
            .pointerInput(enabled) {
                detectVerticalDragGestures { change, _ -> change.consume() }
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // content 为 RowScope lambda，Row 提供作用域；内容统一白色（primary 填色上）。
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

@Composable
internal actual fun PlatformOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    // COUI 次级按钮：与「关注」主按钮成对使用。半透明中性胶囊、无描边，
    // 保留跟手高光与按钮反馈，和弹窗里的 Secondary 按钮一致。
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val secondarySurface = if (isDark) Color(0x1AFFFFFF) else Color(0x14000000)
    val source = remember { MutableInteractionSource() }
    val (lightInput, drawLight) =
        rememberCouiSpotlight(
            interactive = enabled,
            dark = isDark,
            preset = SpotlightPreset.OpaqueMedium2,
            cancelOnConsumedMove = true,
        )
    androidx.compose.foundation.layout.Row(
        modifier
            .heightIn(min = 40.dp)
            .then(lightInput)
            .clip(CouiCapsuleShape)
            .drawWithContent {
                drawRect(secondarySurface)
                drawContent()
                drawLight?.invoke(this)
            }
            .couiButtonFeedback(isDark, source, enabled, pressFeedback = true)
            .pointerInput(enabled) {
                detectVerticalDragGestures { change, _ -> change.consume() }
            }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

/**
 * 个人主页关注按钮：优先走 COUI 原厂 Button 的独立采样模糊材质，
 * 低版本回退到既有实色胶囊（同样保留凝光/轮廓光/跟手反馈）。
 */
@Composable
internal actual fun PlatformProfileFollowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    primary: Boolean,
) {
    if (android.os.Build.VERSION.SDK_INT >= 34) {
        val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
        val accent = MaterialTheme.colorScheme.primary
        val backdrop = rememberCouiBackdrop()
        Box(modifier) {
            // 独立兄弟采样源：先铺不透明底并挂 backdrop，避免按钮自身重入采样。
            Box(
                Modifier
                    .matchParentSize()
                    .couiBackdrop(backdrop)
                    .background(MaterialTheme.colorScheme.background),
            )
            // COUI 17.0.1 起 text 重载废弃，改用尾随 content 槽位。
            com.itos.coui.button.Button(
                onClick = onClick,
                enabled = enabled,
                backdrop = backdrop,
                dark = isDark,
                style = if (primary) CouiButtonStyle.Primary else CouiButtonStyle.Secondary,
                colors =
                    if (primary) {
                        CouiButtonDefaults.primaryColors(accent)
                    } else {
                        CouiButtonDefaults.secondaryColors(isDark)
                    },
                modifier = Modifier.widthIn(min = 88.dp).heightIn(min = 40.dp),
            ) {
                androidx.compose.material3.Text(
                    text = text,
                    maxLines = 1,
                    color = com.itos.coui.theme.LocalCouiContentColor.current,
                )
            }
        }
    } else if (primary) {
        PlatformFilledTonalButton(onClick = onClick, modifier = modifier, enabled = enabled) {
            androidx.compose.material3.Text(text = text, color = Color.White)
        }
    } else {
        PlatformOutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled) {
            androidx.compose.material3.Text(text = text, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

/** 危险操作胶囊按钮：红色强调底 + 白色文字。 */
@Composable
internal actual fun PlatformErrorButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit,
) {
    androidx.compose.material3.Button(
        onClick = onClick,
        modifier = modifier,
        content = content,
        enabled = enabled,
        shape = CircleShape,
        colors =
            androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = Color.White,
                disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.38f),
                disabledContentColor = Color.White.copy(alpha = 0.6f),
            ),
    )
}

@Composable
internal actual fun PlatformIconButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    // COUI 顶栏作用域内统一为凝光 TopAppBarButton（个人主页右上角等按钮），
    // 其余位置保持 Material IconButton。
    dev.dimension.flare.ui.component.ToolbarGlowButtonHost(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}
