package dev.dimension.flare.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.unit.dp
import com.itos.coui.topappbar.TopAppBarButton
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 顶栏操作按钮：在 COUI 顶栏作用域内（API 34+）使用带凝光视效的 TopAppBarButton，
 * 其余场景回退到 Material IconButton。
 *
 * 该函数仅用于 COUI TopAppBar 的 actions/navigationIcon 槽位；此时 COUI 库会向
 * 作用域提供 LocalCouiToolbarBackdrop，TopAppBarButton 才能正确渲染凝光材质。
 * （LocalFlareCouiToolbarScope 声明已下沉至 compose-ui androidMain。）
 */
@Composable
fun CouiTopBarIconButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // 优先用顶栏/顶栏宿主显式注入的采样源（LocalFlareToolbarBackdrop）：
    // 普通页面顶栏由 FlareTopAppBar 提供（正文 backdrop）；COUI sheet 的 plainSurface
    // 顶栏提供独立 surfaceSource——若直接取 LocalFlareCouiBackdrop（窗口源），
    // 按钮凝光会把 sheet 底下的主界面内容透出来（撰写弹窗「按钮透底」）。
    val backdrop = LocalFlareToolbarBackdrop.current ?: LocalFlareCouiBackdrop.current
    if (backdrop != null && LocalFlareCouiToolbarScope.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        // 显式用 TopAppBarSurface 建立顶栏效果作用域（LocalCouiToolbarBackdrop），
        // 兼容自绘大标题顶栏——否则 TopAppBarButton 抛「必须位于顶栏效果作用域内」。
        com.itos.coui.topappbar.TopAppBarSurface(backdrop = backdrop, backgroundAlpha = 0f) {
            TopAppBarButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier,
            ) {
                androidx.compose.material3.Icon(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
        ) {
            FAIcon(
                imageVector = imageVector,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * 头像专用顶栏凝光按钮：与 [CouiIconButton] 同款凝光材质，但不把 content 压缩到 20dp，
 * 让头像可按自身尺寸（如 40dp）填满按钮。用于首页左上角头像，与右上角凝光按钮同款。
 */
@Composable
fun CouiAvatarTopBarButton(
    onClick: () -> Unit,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalFlareToolbarBackdrop.current ?: LocalFlareCouiBackdrop.current
    // 长按：顶栏按钮自身只处理单击，这里在 Initial 阶段旁路观察长按（不消费事件），
    // 触发后吞掉紧随其后的那次 click，避免「导出日志 + 打开侧栏」同时发生。
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnClick by rememberUpdatedState(onClick)
    var longPressConsumedClick by remember { mutableStateOf(false) }
    val longPressWatcher =
        Modifier.pointerInput(Unit) {
            if (currentOnLongClick == null) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val up =
                    withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    }
                if (up == null) {
                    longPressConsumedClick = true
                    currentOnLongClick?.invoke()
                }
            }
        }
    val clickGate: () -> Unit = {
        if (longPressConsumedClick) longPressConsumedClick = false else currentOnClick()
    }
    if (backdrop != null && LocalFlareCouiToolbarScope.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        com.itos.coui.topappbar.TopAppBarSurface(backdrop = backdrop, backgroundAlpha = 0f) {
            TopAppBarButton(
                onClick = clickGate,
                enabled = enabled,
                modifier = modifier.then(longPressWatcher),
            ) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    content()
                }
            }
        }
    } else {
        IconButton(
            onClick = clickGate,
            modifier = modifier.then(longPressWatcher),
            enabled = enabled,
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

/**
 * 与 Material3 [IconButton] 签名兼容的顶栏按钮替身。
 *
 * 通过全局 import 别名替换，使页面顶栏 actions/navigationIcon 中的按钮在 COUI 顶栏作用域内
 * 自动呈现凝光视效；脱离该作用域（如列表项、播放器控制）时行为与 Material IconButton 完全一致。
 */
@Composable
fun CouiIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
    interactionSource: MutableInteractionSource = androidx.compose.runtime.remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    // 同 CouiTopBarIconButton：优先取顶栏宿主注入的采样源，避免 sheet 内透底。
    val backdrop = LocalFlareToolbarBackdrop.current ?: LocalFlareCouiBackdrop.current
    if (backdrop != null && LocalFlareCouiToolbarScope.current && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        // 显式用 TopAppBarSurface 建立顶栏效果作用域，兼容自绘大标题顶栏。
        com.itos.coui.topappbar.TopAppBarSurface(backdrop = backdrop, backgroundAlpha = 0f) {
            TopAppBarButton(
                onClick = onClick,
                enabled = enabled,
                modifier = modifier,
            ) {
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    content()
                }
            }
        }
    } else {
        IconButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = colors,
            interactionSource = interactionSource,
            content = content,
        )
    }
}

/**
 * 顶栏「选项卡选择」凝光胶囊：与头像按钮同一套材质语言，文字 + 图标 + ↕ 箭头整体可点。
 * 非 COUI 顶栏场景回退为普通胶囊底色，保证布局与观感一致。
 */
@Composable
fun CouiTabTopBarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    // 第 5 项：改用个人主页「关注」按钮同款 filled-tonal 胶囊，但底色为半透明中性色，
    // 不使用主题色；同时不再包 COUI TopAppBarButton（其凝光胶囊与目标样式不一致）。
    androidx.compose.foundation.layout.Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(20.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(20.dp),
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
