package dev.dimension.flare.ui.component.status

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import dev.dimension.flare.data.datasource.microblog.ActionMenu
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.dimension.flare.ui.component.AnimatedNumber
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.platform.PlatformText
import dev.dimension.flare.ui.component.platform.couiMenuTouchAnchor
import dev.dimension.flare.ui.component.platform.rememberCouiMenuTouchAnchor
import dev.dimension.flare.ui.component.platform.PlatformTextStyle
import dev.dimension.flare.ui.component.platform.rippleIndication
import dev.dimension.flare.ui.model.UiNumber
import dev.dimension.flare.ui.theme.PlatformContentColor
import dev.dimension.flare.ui.theme.PlatformTheme

internal fun UiNumber?.visibleActionNumber(showNumbers: Boolean): UiNumber? = this?.takeIf { showNumbers && it.humanized.isNotEmpty() }

@Composable
public fun StatusActionButton(
    icon: ImageVector,
    number: UiNumber?,
    onClicked: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = PlatformContentColor.current,
    contentDescription: String? = null,
    enabled: Boolean = true,
    withTextMinWidth: Boolean = false,
    isStretched: Boolean = false,
    iconSize: Dp = StatusComponentDefaults.actionIconSize,
    iconWidth: Dp = minOf(iconSize, StatusComponentDefaults.actionIconSlotWidth),
    /** 顶栏凝光按钮模式：渲染为 COUI TopAppBarButton（个人主页右上角菜单触发钮等）。 */
    useToolbarGlow: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val appearanceSettings = LocalTimelineAppearance.current
    val iconSlotWidth = maxOf(StatusComponentDefaults.actionIconSlotWidth, iconWidth)
    val displayNumber = number.visibleActionNumber(appearanceSettings.showNumbers)
    val actionDescription = contentDescription?.takeIf { it.isNotBlank() }
    val accessibilityDescription =
        listOfNotNull(
            actionDescription,
            displayNumber?.humanized,
        ).joinToString(separator = ", ")
    val accessibilityModifier =
        if (actionDescription != null) {
            Modifier
                // Keep the action separate from the clickable post that contains it.
                .semantics(mergeDescendants = true) {}
                .clearAndSetSemantics {
                    this.contentDescription = accessibilityDescription
                    role = Role.Button
                    if (!enabled) {
                        disabled()
                    }
                    onClick {
                        if (enabled) {
                            onClicked.invoke()
                            true
                        } else {
                            false
                        }
                    }
                }
        } else {
            Modifier
        }
    val actionIcon: @Composable () -> Unit = {
        // Keep the icon mounted across scroll transitions; animate only color changes.
        val contentColor = PlatformContentColor.current
        // 顶栏凝光模式（个人主页右上角「…」等）图标与旁边分享按钮（FAIcon 默认 20dp）同尺寸，
        // 否则 16dp 的列表 action 图标在顶栏里显得小一圈。
        val effectiveIconSize = if (useToolbarGlow) maxOf(iconSize, 20.dp) else iconSize
        val effectiveIconWidth = if (useToolbarGlow) maxOf(iconWidth, 20.dp) else iconWidth
        AnimatedContent(
            color,
            transitionSpec = {
                if (targetState == contentColor) {
                    fadeIn() togetherWith fadeOut()
                } else {
                    fadeIn() +
                        scaleIn(
                            animationSpec =
                                spring(
                                    stiffness = Spring.StiffnessMediumLow,
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                ),
                        ) togetherWith scaleOut() + fadeOut()
                }.using(SizeTransform(clip = false))
            },
        ) { color ->
            FAIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier =
                    Modifier
                        .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
                        .clickable(
                            onClick = onClicked,
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication =
                                rippleIndication(
                                    bounded = false,
                                    radius = 20.dp,
                                    color = Color.Unspecified,
                                ),
                        ).then(
                            if (useToolbarGlow) {
                                // 顶栏模式：纯 20dp 方形图标，不使用列表 action 的槽位尺寸，
                                // 让 TopAppBarButton 的 48dp 圆形玻璃底保持正圆。
                                Modifier.size(20.dp)
                            } else {
                                Modifier
                                    .size(
                                        width = iconSlotWidth,
                                        height = maxOf(effectiveIconSize, StatusComponentDefaults.actionIconSize),
                                    ).wrapContentSize()
                                    .size(width = effectiveIconWidth, height = effectiveIconSize)
                            },
                        ),
                tint = color,
            )
        }
    }
    if (useToolbarGlow) {
        // 顶栏模式：与左上角返回键、左侧分享按钮同款的凝光「圆形」按钮。
        // 关键：不能把列表 action 的 modifier（RightAligned 下带固定 .width(...)）传给
        // TopAppBarButton——非方形约束会把圆形玻璃底压成「圆角矩形且小一圈」。
        // 这里丢弃该宽度约束，让 TopAppBarButton 用自身 48dp 圆形尺寸，与分享按钮一致。
        dev.dimension.flare.ui.component.ToolbarGlowButtonHost(
            onClick = onClicked,
            enabled = enabled,
            modifier = androidx.compose.ui.Modifier,
        ) {
            actionIcon()
        }
        return
    }
    Row(
        modifier =
            modifier
                .then(accessibilityModifier)
                .alpha(if (enabled) 1f else 0.4f)
                .padding(StatusComponentDefaults.actionButtonPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(StatusComponentDefaults.actionLabelSpacing),
    ) {
        if (withTextMinWidth && displayNumber == null) {
            Box(
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(StatusComponentDefaults.actionLabelSpacing),
                ) {
                    Spacer(Modifier.width(iconSlotWidth))
                    PlatformText(
                        "0000",
                        color = Color.Transparent,
                    )
                }
                actionIcon()
            }
        } else {
            actionIcon()
        }
        if (displayNumber != null) {
            Box(
                modifier = Modifier.align(Alignment.CenterVertically),
            ) {
                if (withTextMinWidth) {
                    PlatformText(
                        "0000",
                        color = Color.Transparent,
                    )
                }
                AnimatedNumber(
                    number = displayNumber,
                    color = color,
                    overflow = if (isStretched) TextOverflow.Ellipsis else TextOverflow.Clip,
                    softWrap = !isStretched,
                    modifier =
                        Modifier
                            .then(if (isStretched) Modifier.clipToBounds() else Modifier)
                            .pointerHoverIcon(if (enabled) PointerIcon.Hand else PointerIcon.Default)
                            .clickable(
                                onClick = onClicked,
                                enabled = enabled,
                                interactionSource = interactionSource,
                                indication = null,
                            ),
                )
            }
        }
    }
}

@Composable
internal fun StatusActionGroup(
    icon: ImageVector,
    number: UiNumber?,
    iconSize: Dp,
    iconWidth: Dp,
    modifier: Modifier = Modifier,
    color: Color = PlatformContentColor.current,
    contentDescription: String? = null,
    enabled: Boolean = true,
    withTextMinWidth: Boolean = false,
    isStretched: Boolean = false,
    useToolbarGlow: Boolean = false,
    subMenus: @Composable dev.dimension.flare.ui.component.platform.PlatformDropdownMenuScope.(closeMenu: () -> Unit, isMenuShown: Boolean) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    Box(
        modifier = modifier,
    ) {
        StatusActionButton(
            icon = icon,
            number = number,
            contentDescription = contentDescription,
            onClicked = {
                showMenu = true
            },
            color = color,
            enabled = enabled,
            withTextMinWidth = withTextMinWidth,
            isStretched = isStretched,
            iconSize = iconSize,
            iconWidth = iconWidth,
            useToolbarGlow = useToolbarGlow,
        )
        dev.dimension.flare.ui.component.platform.PlatformDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
        ) {
            CompositionLocalProvider(
                PlatformContentColor provides PlatformTheme.colorScheme.text,
                PlatformTextStyle provides PlatformTheme.typography.body,
            ) {
                subMenus.invoke(
                    this,
                    { showMenu = false },
                    showMenu,
                )
            }
        }
    }
}
