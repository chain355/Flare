package dev.dimension.flare.ui.component.status

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import dev.dimension.flare.data.datasource.microblog.ActionMenu
import kotlinx.collections.immutable.ImmutableList

/**
 * 长按帖子呼出的悬浮操作栏（分享 / 翻译 / 收藏 / 点赞等）。
 *
 * 交互设计：时间线卡片不再常驻底部操作栏——长按卡片任意位置，在**按压点下方**弹出
 * 一条 COUI 凝光胶囊操作栏，松手后点击条目执行对应动作。
 *
 * 各平台实现：
 * - Android：COUI 组件库原厂 FloatingToolbar（凝光材质 + 背景模糊 + 进退场动画）；
 * - JVM/桌面：Material 表面兜底（无 COUI 材质）。
 */
@Composable
internal expect fun StatusFloatingActionBar(
    items: ImmutableList<ActionMenu>,
    /** 卡片上的菜单锚点令牌（由 rememberStatusMenuAnchorToken 生成）。 */
    anchorToken: Any?,
    onDismiss: () -> Unit,
    /** 允许宿主拦截自定义菜单项（如「添加本地过滤词」）；返回 true 表示已消费。 */
    onItemClickOverride: ((ActionMenu.Item) -> Boolean)? = null,
)

/** 菜单锚点令牌：Android 侧是 COUI CouiMenuAnchor，需要提前挂在卡片上记录触点。 */
@Composable
internal expect fun rememberStatusMenuAnchorToken(): Any?

internal expect fun Modifier.statusMenuAnchorToken(token: Any?): Modifier

internal expect fun openStatusMenuToken(
    token: Any?,
    onOpen: () -> Unit,
)

/** 把 ActionMenu 列表摊平成可展示的条目；Group 直接展开为全部子项。 */
internal fun ImmutableList<ActionMenu>.floatingBarItems(): List<ActionMenu.Item> =
    flatMap { action ->
        when (action) {
            is ActionMenu.Item -> listOf(action)
            is ActionMenu.Group -> action.actions.flatMap { it.flattenMenuItems() }
            ActionMenu.Divider -> emptyList()
        }
    }.filter { it.enabled }

private fun ActionMenu.flattenMenuItems(): List<ActionMenu.Item> =
    when (this) {
        is ActionMenu.Item -> listOf(this)
        is ActionMenu.Group -> actions.flatMap { it.flattenMenuItems() }
        ActionMenu.Divider -> emptyList()
    }
