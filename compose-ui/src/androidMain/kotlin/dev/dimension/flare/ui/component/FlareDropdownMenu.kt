package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.backdrop.CouiBackdrop
import com.itos.coui.backdrop.drawCouiBackdrop
import kotlin.math.roundToInt

/*
 * COUI 凝光弹出菜单（与首页左上角 COUI ChoiceMenu 样式统一）：
 *
 * 交互与视觉参数完全对齐 com.itos.coui.menu.Menu 源码：
 *  - 条目高 40dp、状态层水平内缩 8dp、内容水平留白 12dp、内容垂直留白 8dp；
 *  - 菜单最小宽 160dp、最大宽 256dp，容器宽度按 IntrinsicSize.Max 收缩；
 *  - 按压胶囊（预选框）在条目间以 spring(dampingRatio=1, stiffness=1754.5962) 滑动；
 *  - 按下滑动可在条目间切换预选（带触觉反馈），松手提交当前预选项；
 *  - 按住菜单拖动时菜单跟手（couiTouchMotion 橡皮筋形变）；
 *  - 表面为背景模糊玻璃 + 凝光轮廓光。
 */

/** 库内菜单条目度量（Menu.kt）。 */
internal val FlareMenuItemHeight = 40.dp
internal val FlareMenuItemStateHorizontalInset = 8.dp
internal val FlareMenuItemContentHorizontalPadding = 12.dp
internal val FlareMenuContentVerticalPadding = 8.dp
internal val FlareMenuMinWidth = 160.dp
internal val FlareMenuMaxWidth = 256.dp
internal val FlareMenuRadius = 28.dp
/** 分隔区总高：与库内 CouiMenuDividerHeight 一致（gap 5dp × 2 + 1dp 线）。 */
internal val FlareMenuDividerHeight = 8.dp

/** 菜单条目的注册句柄：命中测试与预选框定位都基于它测得的几何。 */
internal class FlareMenuRowRef {
    var topPx by mutableFloatStateOf(0f)
    var heightPx by mutableFloatStateOf(0f)
    var enabled: Boolean = true
    var onClick: (() -> Unit)? = null
}

/** 当前菜单的条目注册表；仅在 COUI 菜单表面内非空。 */
internal val LocalFlareMenuRows =
    staticCompositionLocalOf<androidx.compose.runtime.snapshots.SnapshotStateList<FlareMenuRowRef>?> { null }

@Composable
public fun FlareDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = com.itos.coui.menu.rememberCouiWindowBackdrop()
    if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        CouiMenuSurface(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            properties = properties,
            backdrop = backdrop,
            content = content,
        )
    } else if (expanded) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            properties = properties,
            shape = MaterialTheme.shapes.medium,
            content = content,
        )
    }
}

/** COUI 菜单表面：玻璃底 + 条目预选胶囊 + 滑动选择 + 跟手形变。 */
@Composable
private fun CouiMenuSurface(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: PopupProperties,
    backdrop: CouiBackdrop,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val hapticFeedback = LocalHapticFeedback.current
    val rows = remember { mutableStateListOf<FlareMenuRowRef>() }
    // 预选（按压）状态：pressedIndex 驱动胶囊显隐，indicatorIndex 驱动胶囊位置。
    var pressedIndex by remember { mutableStateOf<Int?>(null) }
    var indicatorIndex by remember { mutableStateOf<Int?>(null) }
    val density = LocalDensity.current

    // COUI 退场动画：库 CouiMenuMotion.animateTo(false) 用 spring 把 scale/opacity 归零，
    // visible 一直保持到动画结束才让 Popup 消失。参数照搬库 CloseScaleSpring /
    // CloseOpacitySpring（menuSpring(response=0.21f / 0.23f, bounce=0) → 临界阻尼）。
    // 入场用 CouiMenuOpenScaleSpring（response=0.40f, bounce=0.20f）的同款弹性。
    var visible by remember { mutableStateOf(expanded) }
    // 动画进度 0=完全收起、1=完全展开；scale 与 opacity 共用，配套锚点淡出。
    val appear = remember { Animatable(if (expanded) 1f else 0f) }
    val currentExpanded by rememberUpdatedState(expanded)
    LaunchedEffect(expanded) {
        if (expanded) {
            visible = true
            appear.animateTo(
                1f,
                androidx.compose.animation.core.spring(
                    dampingRatio = 0.80f, // 1 - bounce(0.20)
                    stiffness = (2f * Math.PI / 0.40f).let { (it * it).toFloat() }, // ≈246.7
                ),
            )
        } else {
            appear.animateTo(
                0f,
                androidx.compose.animation.core.spring(
                    dampingRatio = 1f,
                    stiffness = (2f * Math.PI / 0.21f).let { (it * it).toFloat() }, // ≈896
                ),
            )
            visible = false
        }
    }

    fun hitRowAt(y: Float): Int? {
        if (y < 0f) return null
        rows.forEachIndexed { index, ref ->
            if (ref.enabled && ref.heightPx > 0f && y >= ref.topPx && y < ref.topPx + ref.heightPx) return index
        }
        return null
    }

    // 实时模糊：菜单展开期间按帧 invalidate 窗口 backdrop，令玻璃采样持续刷新。
    // 对普通 Compose 内容（滚动、控件动画等）即可实时跟随；视频画面由 SurfaceView 渲染，
    // 不进入 Compose layer，COUI backdrop 无法直接录到其像素——此处逐帧刷新至少保证
    // 播放器控件/进度条动画与菜单模糊同步更新，避免整块背景完全冻结。
    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        // COUI 的 CouiBackdrop.invalidate$coui() 为 internal 且仅置位 redrawSignal，
        // 用反射调用以触发采样源逐帧重录（对普通 Compose 内容实时；SurfaceView 视频帧
        // 不在 Compose layer 中，平台限制无法直接采样，仅同步播放器控件动画）。
        val invalidateMethod =
            runCatching {
                com.itos.coui.backdrop.CouiBackdrop::class.java
                    .getDeclaredMethod("invalidate" + '$' + "coui")
                    .apply { isAccessible = true }
            }.getOrNull()
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                // 限频 ~30fps：每 33ms 失效一次，避免逐帧全量录制带来的开销。
                if (now - last >= 33_000_000L) {
                    last = now
                    runCatching { invalidateMethod?.invoke(backdrop) }
                }
            }
        }
    }

    if (!visible) return
    Popup(
        alignment = Alignment.BottomStart,
        offset = IntOffset(0, with(density) { 8.dp.roundToPx() }),
        onDismissRequest = onDismissRequest,
        properties = properties,
    ) {
        Column(
            modifier =
                modifier
                    .widthIn(min = FlareMenuMinWidth, max = FlareMenuMaxWidth)
                    .width(IntrinsicSize.Max)
                    // 关键：玻璃表面必须在「无几何变换」的坐标空间里采样 backdrop。
                    // 图一（CouiAvatarMenu）的 flareGlassSurface 直接套在内容上、没有
                    // graphicsLayer 形变，所以边缘模糊正常；此前图二在玻璃层外叠加了
                    // scale/translation 形变，改变了 backdrop.draw(this, target) 的全局坐标
                    // 映射，导致边缘采样错位、模糊几乎看不见。这里只对整层做 alpha 淡入淡出
                    // （库 CloseOpacitySpring 观感），不再做几何形变，与图一完全同构。
                    .graphicsLayer { alpha = appear.value }
                    .flareGlassSurface(
                        backdrop = backdrop,
                        isDark = isDark,
                        shape = RoundedCornerShape(FlareMenuRadius),
                        // 与图一 CouiAvatarMenu 完全同款材质，确保两处菜单视觉统一。
                        blur = 30.dp,
                        tintColor = if (isDark) Color(0xB31E1E1E) else Color(0x99FFFFFF),
                        edgeColor = if (isDark) Color(0x3FFFFFFF) else Color(0x59FFFFFF),
                    )
                    .padding(vertical = FlareMenuContentVerticalPadding),
        ) {
            Box {
                // 按压预选胶囊：单个状态层在条目之间滑动（与 COUI 原厂菜单一致）。
                val indicatorRef = indicatorIndex?.let { rows.getOrNull(it) }
                val progress = remember { Animatable(0f) }
                LaunchedEffect(pressedIndex != null) {
                    if (pressedIndex != null) {
                        progress.animateTo(1f, tween(60))
                    } else {
                        progress.animateTo(0f, tween(150))
                    }
                }
                val animatedTop =
                    animateDpAsState(
                        targetValue = indicatorRef?.topPx?.let { with(density) { it.toDp() } } ?: 0.dp,
                        animationSpec = spring(dampingRatio = 1f, stiffness = 1754.5962f),
                        label = "flareMenuPressedIndicator",
                    )
                val maskColor = if (isDark) Color(0x26FFFFFF) else Color(0x14000000)
                if (indicatorRef != null) {
                    Box(
                        modifier =
                            Modifier
                                .offset(y = animatedTop.value)
                                .padding(horizontal = FlareMenuItemStateHorizontalInset)
                                .fillMaxWidth()
                                .height(with(density) { indicatorRef.heightPx.toDp() })
                                .clip(RoundedCornerShape(FlareMenuRadius))
                                .graphicsLayer { alpha = progress.value }
                                .drawBehind { drawRect(maskColor) },
                    )
                }
                Column(
                    modifier =
                        Modifier
                            .pointerInput(hapticFeedback) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val downEvent = awaitPointerEvent()
                                        if (downEvent.changes.count { it.pressed } != 1) continue
                                        val down =
                                            downEvent.changes.firstOrNull {
                                                it.pressed && !it.previousPressed && !it.isConsumed
                                            } ?: continue
                                        var pending = hitRowAt(down.position.y)
                                        val initialIndex = pending
                                        var movedBetweenItems = false
                                        if (pending != null) {
                                            pressedIndex = pending
                                            indicatorIndex = pending
                                        }
                                        var pointerPressed = true
                                        while (pointerPressed) {
                                            val event = awaitPointerEvent()
                                            if (event.changes.count { it.pressed } > 1) {
                                                // 多指：取消本次预选（与库内行为一致）。
                                                event.changes.forEach { it.consume() }
                                                pending = null
                                                break
                                            }
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                if (change == null) pending = null
                                                pointerPressed = false
                                            } else {
                                                val next =
                                                    if (change.position.x in 0f..size.width.toFloat()) {
                                                        hitRowAt(change.position.y)
                                                    } else {
                                                        null
                                                    }
                                                if (next == null && pending != null) {
                                                    movedBetweenItems = true
                                                    pending = null
                                                    pressedIndex = null
                                                } else if (next != null && next != pending) {
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    pending = next
                                                    pressedIndex = next
                                                    indicatorIndex = next
                                                    if (next != initialIndex) movedBetweenItems = true
                                                }
                                                if (movedBetweenItems || pending == null) change.consume()
                                            }
                                        }
                                        if (movedBetweenItems) {
                                            pending?.let { idx ->
                                                rows.getOrNull(idx)?.onClick?.invoke()
                                            }
                                        }
                                        pressedIndex = null
                                    }
                                }
                            },
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalFlareMenuRows provides rows,
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * COUI 菜单条目行：40dp 行高、12dp 内容水平留白、按压无涟漪（预选胶囊负责反馈）。
 * 在 COUI 菜单表面内自动注册几何供命中测试与预选框使用；独立使用时退化为普通行。
 */
@Composable
public fun FlareMenuRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val rows = LocalFlareMenuRows.current
    val ref = remember { FlareMenuRowRef() }
    if (rows != null) {
        remember(ref) { rows.add(ref) }
        DisposableEffect(ref) {
            onDispose { rows.remove(ref) }
        }
        ref.enabled = enabled
        ref.onClick = onClick
    }
    val currentOnClick by rememberUpdatedState(onClick)
    val indication =
        if (rows != null) null else androidx.compose.material3.ripple()
    Row(
        modifier =
            modifier
                .heightIn(min = FlareMenuItemHeight)
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = indication,
                    onClick = { currentOnClick() },
                )
                .let {
                    if (rows != null) {
                        it.onGloballyPositioned { coords ->
                            if (coords.isAttached) {
                                ref.topPx = coords.positionInParent().y
                                ref.heightPx = coords.size.height.toFloat()
                            }
                        }
                    } else {
                        it
                    }
                }
                .padding(horizontal = FlareMenuItemContentHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides
                androidx.compose.material3.LocalContentColor.current.copy(alpha = if (enabled) 1f else 0.38f),
            // 未显式指定样式的 Text 继承库菜单字体（CouiTheme.typography.menuItem），与原厂菜单排版一致。
            androidx.compose.material3.LocalTextStyle provides
                com.itos.coui.theme.CouiTheme.typography.menuItem,
        ) {
            content()
        }
    }
}

/** COUI 菜单分隔区：总高 8dp、1dp 细线、水平 12dp 内缩（与库内一致，非命中区）。 */
@Composable
public fun FlareMenuDivider(modifier: Modifier = Modifier) {
    val color = androidx.compose.material3.LocalContentColor.current.copy(alpha = 0.12f)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(FlareMenuDividerHeight)
                .padding(horizontal = FlareMenuItemContentHorizontalPadding)
                .padding(vertical = 3.5.dp)
                .background(color, RoundedCornerShape(0.5.dp)),
    )
}

/**
 * 统一菜单条目：COUI 列表式条目（40dp 行高、12dp 内容水平留白、无前导图标），
 * 与 COUI 库菜单（首页左上角样式）完全同款：按压由预选胶囊反馈（无涟漪），
 * 支持按下滑动切换预选、松手提交；不在 COUI 菜单内时回退为普通涟漪行。
 *
 * 签名与 Material3 `DropdownMenuItem` 对齐；有意忽略 [leadingIcon]/[colors]/[contentPadding]/
 * [interactionSource]，保证菜单只呈现「文字 + 可选尾标」的干净列表形态。
 */
@Composable
public fun FlareMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: androidx.compose.material3.MenuItemColors? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
) {
    FlareMenuRow(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
    ) {
        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) { text() }
        trailingIcon?.invoke()
    }
}

/** compose-ui 模块内的 COUI 凝光玻璃表面（与应用层同名实现保持一致视觉）。 */
@Composable
internal fun Modifier.flareGlassSurface(
    backdrop: CouiBackdrop,
    isDark: Boolean,
    shape: Shape = RoundedCornerShape(28.dp),
    blur: Dp = 30.dp,
    /** 覆盖默认的表面罩色（不透明度即视觉「磨砂浓度」）。 */
    tintColor: Color? = null,
    /** 覆盖默认的凝光边缘描光色。 */
    edgeColor: Color? = null,
): Modifier {
    val tint = tintColor ?: if (isDark) Color(0xB31E1E1E) else Color(0x99FFFFFF)
    val edge = edgeColor ?: if (isDark) Color(0x3FFFFFFF) else Color(0x59FFFFFF)
    return this.then(
        Modifier.drawCouiBackdrop(
            backdrop,
            { shape },
            {
                blur(blur.toPx())
            },
            onDrawSurface = {
                val radius =
                    when (val outline = shape.createOutline(size, layoutDirection, this)) {
                        is Outline.Rounded -> outline.roundRect.topLeftCornerRadius
                        // 矩形表面：圆角必须为 0，否则会按半高绘制成胶囊，四周出现缺口。
                        is Outline.Rectangle -> CornerRadius.Zero
                        else -> CornerRadius(size.height / 2f)
                    }
                drawRoundRect(
                    color = tint,
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = edge,
                    cornerRadius = radius,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            },
            // 边缘模糊修复（与 app 模块 flareGlassSurface 同步）：采样内容默认只覆盖表面
            // bounds，blur() 扩出的 padding 外沿是透明的 → 边缘模糊大量依赖 Clamp 延伸，
            // 观感「菜单左右两侧能看清下方内容」。四向平铺源内容填充 padding 外沿。
            onDrawBackdrop = { inner ->
                inner()
                val pad = kotlin.math.ceil(blur.toPx())
                if (pad > 0f) {
                    val w = size.width
                    val h = size.height
                    translate(-w, 0f) { inner() }
                    translate(w, 0f) { inner() }
                    translate(0f, -h) { inner() }
                    translate(0f, h) { inner() }
                }
            },
        ),
    )
}
