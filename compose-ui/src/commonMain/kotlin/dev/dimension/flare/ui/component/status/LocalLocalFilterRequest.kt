package dev.dimension.flare.ui.component.status

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 帖子长按菜单里的「添加本地过滤词」请求通道。
 *
 * compose-ui 在公共层，拿不到应用层的过滤器仓储与半屏面板，
 * 因此这里只登记一个「把帖子正文抛给宿主」的回调；宿主（首页）注册后菜单项才出现，
 * 页面销毁时注销，避免菜单项出现在没有面板可弹的页面。
 *
 * [available] 单独用 State 暴露「是否有人接收」，避免把回调本身放进 State 造成
 * 每次重组都写入新 lambda 的死循环。
 */
public object LocalFilterRequests {
    private var callback: ((String) -> Unit)? = null

    public var available: Boolean by mutableStateOf(false)
        private set

    public fun register(handler: ((String) -> Unit)?) {
        callback = handler
        available = handler != null
    }

    public fun request(text: String) {
        callback?.invoke(text)
    }
}

/** 自定义菜单项的稳定标识，宿主据此拦截点击而不是走 ActionMenu 默认行为。 */
public const val LocalFilterActionKey: String = "flare.local_filter.add"
