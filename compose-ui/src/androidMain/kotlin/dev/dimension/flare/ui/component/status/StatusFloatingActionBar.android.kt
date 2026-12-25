package dev.dimension.flare.ui.component.status

import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.menu.CouiMenuAnchor
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.menu.Menu
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiColor
import com.itos.coui.theme.LocalCouiDarkTheme
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Ellipsis
import dev.dimension.flare.data.datasource.microblog.ActionMenu
import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.model.ClickContext
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 长按帖子呼出的操作菜单。
 *
 * 第 1 / 12 项：
 * - 改用 COUI 组件库原生的 [Menu]（与设置页「菜单」演示同款：暗色圆角浮层、条目带图标、
 *   红色动作沿用系统强调红），不再自绘胶囊悬浮条；
 * - 菜单锚点不再锁在卡片右侧：Popup 直接落在按压点（[anchor] 是窗口坐标），
 *   并在该点放一个 1dp 锚点元素，库菜单从手指正下方弹出，靠近屏幕边缘时自动翻转到上方/内侧。
 */
@Composable
internal actual fun StatusFloatingActionBar(
    items: ImmutableList<ActionMenu>,
    anchorToken: Any?,
    onDismiss: () -> Unit,
    onItemClickOverride: ((ActionMenu.Item) -> Boolean)?,
) {
    val entries = remember(items) { items.floatingBarItems() }
    if (entries.isEmpty()) return
    val backdrop = rememberCouiWindowBackdrop()
    val isDark = LocalCouiDarkTheme.current == true
    val uriHandler = LocalUriHandler.current
    val density = LocalDensity.current

    // COUI 菜单材质依赖 API 34 的窗口模糊采样。
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return

    var expanded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { expanded = true }
    val scope = rememberCoroutineScope()
    // 菜单收起是弹簧动画：立刻把整个浮层移出组合会让 Menu 来不及播退场。
    // 先把 expanded 置 false 让库播完收起，再通知宿主移除。
    fun closeMenu(after: (() -> Unit)? = null) {
        expanded = false
        scope.launch {
            delay(320)
            if (after != null) after()
            onDismiss()
        }
    }

    val menuItems =
        entries.mapIndexed { index, item ->
            CouiMenuItem(
                value = index,
                text = item.text?.asString() ?: "",
                icon = item.icon?.toImageVector() ?: FontAwesomeIcons.Solid.Ellipsis,
                enabled = item.enabled,
                iconTint =
                    when (item.color) {
                        ActionMenu.Item.Color.Red ->
                            if (isDark) CouiColor.Night.RED else CouiColor.Day.RED
                        else -> null
                    },
            )
        }

    // 之前把 Popup 定位成 anchor 点上的 1dp 小窗口，库 Menu 自身的 Popup 会被这个
    // 极小窗口的尺寸约束夹住，导致菜单完全不显示（第 9 项）。
    val menuAnchor = anchorToken as? CouiMenuAnchor ?: return
    Menu(
        expanded = expanded,
        onDismissRequest = {
            closeMenu()
        },
        items = menuItems,
        onItemClick = { item ->
            closeMenu {
                entries.getOrNull(item.value)?.let { target ->
                    if (onItemClickOverride?.invoke(target) == true) return@closeMenu
                    if (target.enabled) {
                        target.onClicked.invoke(ClickContext(launcher = { url -> uriHandler.openUri(url) }))
                    }
                }
            }
        },
        anchor = menuAnchor,
    )
}

@Composable
internal actual fun rememberStatusMenuAnchorToken(): Any? = rememberCouiMenuAnchor()

internal actual fun Modifier.statusMenuAnchorToken(token: Any?): Modifier =
    (token as? CouiMenuAnchor)?.let { couiMenuAnchor(it) } ?: this

internal actual fun openStatusMenuToken(
    token: Any?,
    onOpen: () -> Unit,
) {
    (token as? CouiMenuAnchor)?.open(onOpen)
}
