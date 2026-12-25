package dev.dimension.flare.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import dev.dimension.flare.ui.component.CouiAvatarTopBarButton
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Robot
import com.itos.coui.menu.couiMenuAnchor
import dev.dimension.flare.R
import dev.dimension.flare.common.isRefreshing
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.SearchBar
import dev.dimension.flare.ui.component.SearchBarState
import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.component.platform.isBigScreen
import dev.dimension.flare.ui.component.searchBarPresenter
import dev.dimension.flare.ui.component.searchContent
import dev.dimension.flare.ui.component.status.LazyStatusVerticalStaggeredGrid
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.home.SearchPresenter
import dev.dimension.flare.ui.presenter.invoke
import kotlinx.coroutines.launch
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun SearchScreen(
    initialQuery: String,
    accountType: AccountType,
    onAskAiClick: (String?) -> Unit,
) {
    val state by producePresenter("search_${accountType}_$initialQuery") {
        presenter(
            accountType,
            initialQuery,
        )
    }
    val lazyListState = rememberLazyStaggeredGridState()
    val isBigScreen = isBigScreen()
    val showAskAi = LocalTimelineAppearance.current.aiConfig.agent
    RegisterTabCallback(
        lazyListState = lazyListState,
        onRefresh = {
            state.refresh()
        },
    )
    FlareScaffold(
        topBar = {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                SearchBar(
                    state = state,
                    onSearch = {
                        state.commitSearch(it)
                    },
                    trailingIcon =
                        state.searchState.selectedAccount?.let { account ->
                            if (!isBigScreen) {
                                {
                                    state.searchState.accounts.onSuccess { accounts ->
                                        var showMenu by remember { mutableStateOf(false) }
                                        val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
                                        // 右上角改为当前账号所属平台名称（不再显示头像），点击弹出账号列表。
                                        // 直接使用 COUI 库的 TopAppBarButton（text 胶囊形态 + search 样式），
                                        // 与搜索栏内置「取消」胶囊完全同款（凝光玻璃底 + 轮廓光 + 按压动效）。
                                        // 宿主 SearchBar 组件已提供 TopAppBarSurface 效果作用域。
                                        // 与首页左上角头像同款：凝光圆钮 + 账号头像；
                                        // 多账号时点按弹出账号列表（CouiChoiceMenu）。
                                        val profile = accounts.firstOrNull { it.key == account.key } ?: account
                                        CouiAvatarTopBarButton(
                                            onClick = {
                                                if (accounts.size > 1) {
                                                    menuAnchor.open { showMenu = true }
                                                }
                                            },
                                            contentDescription = platformDisplayName(account.platformId),
                                            modifier = Modifier.padding(start = 4.dp).couiMenuAnchor(menuAnchor),
                                        ) {
                                            AvatarComponent(
                                                data = profile.avatar,
                                                size = 22.dp,
                                                contentDescription = platformDisplayName(account.platformId),
                                            )
                                        }
                                        // 账号列表统一为 CouiChoiceMenu（与首页左上角同款玻璃浮层）；
                            // 只显示平台图标 + 平台名称，不再显示账号 ID。
                            dev.dimension.flare.ui.component.CouiChoiceMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                items =
                                    accounts.map { profile ->
                                        profile.key.toString() to platformDisplayName(profile.platformId)
                                    },
                                selectedKey = account.key.toString(),
                                onSelect = { key ->
                                    accounts.firstOrNull { it.key.toString() == key }?.let {
                                        state.searchState.setAccount(it)
                                    }
                                },
                                anchor = menuAnchor,
                                iconProvider = { key ->
                                    val item = accounts.firstOrNull { it.key.toString() == key }
                                    val type = item?.platformIcon
                                    when (type) {
                                        is dev.dimension.flare.data.model.IconType.Material -> type.icon.toImageVector()
                                        is dev.dimension.flare.data.model.IconType.Mixed -> type.icon.toImageVector()
                                        else -> pluginPlatformIcon(item?.platformId.orEmpty())
                                    }
                                },
                            )
                                    }
                                }
                            } else {
                                null
                            }
                        },
                    historyFloatingActionButton =
                        if (showAskAi) {
                            {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        onAskAiClick(
                                            state.queryTextState
                                                .text
                                                .toString()
                                                .trim()
                                                .takeIf { it.isNotEmpty() },
                                        )
                                    },
                                    icon = {
                                        FAIcon(
                                            imageVector = FontAwesomeIcons.Solid.Robot,
                                            contentDescription = null,
                                        )
                                    },
                                    text = {
                                        Text(text = stringResource(id = R.string.ask_ai))
                                    },
                                )
                            }
                        } else {
                            null
                        },
                )
            }
        },
    ) { contentPadding ->
        RefreshContainer(
            modifier =
                Modifier
                    .fillMaxSize(),
            indicatorPadding = contentPadding,
            isRefreshing = state.refreshing,
            onRefresh = state::refresh,
            content = {
                LazyStatusVerticalStaggeredGrid(
                    state = lazyListState,
                    contentPadding = contentPadding,
                ) {
                    if (isBigScreen) {
                        state.searchState.accounts.onSuccess { accounts ->
                            if (accounts.size > 1) {
                                item(
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(bottom = 8.dp),
                                    ) {
                                        items(accounts.size) { index ->
                                            val profile = accounts[index]
                                            FilterChip(
                                                selected = state.searchState.selectedAccount?.key == profile.key,
                                                onClick = {
                                                    state.searchState.setAccount(profile)
                                                },
                                                label = {
                                                    Text(profile.handle.display)
                                                },
                                                leadingIcon = {
                                                    AvatarComponent(
                                                        data = profile.avatar,
                                                        size = 18.dp,
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    searchContent(state.searchState)
                }
            },
        )
    }
}

/** 平台 ID → 展示名（账号切换菜单前缀）。 */
internal fun platformDisplayName(platformId: String): String {
    val normalized = platformId.lowercase()
    return when {
        normalized == "xqt" -> "X"
        normalized == "vvo" -> "微博"
        normalized == "bluesky" -> "Bluesky"
        normalized == "mastodon" -> "Mastodon"
        normalized == "misskey" -> "Misskey"
        normalized.contains("telegram") -> "Telegram"
        normalized.contains("coolapk") -> "酷安"
        normalized.contains("bilibili") -> "哔哩哔哩"
        normalized.contains("pixiv") -> "Pixiv"
        normalized.contains("youtube") -> "YouTube"
        normalized.contains("github") -> "GitHub"
        normalized.contains("furrygames") -> "兽人控游戏"
        normalized.contains("myal") -> "MYAL"
        else -> platformId.substringAfterLast('.')
    }
}

@Composable
private fun presenter(
    accountType: AccountType,
    initialQuery: String,
) = run {
    val scope = rememberCoroutineScope()
    val searchBarState = searchBarPresenter(initialQuery)
    val searchState =
        remember(initialQuery, accountType) {
            SearchPresenter(accountType = accountType, initialQuery)
        }.invoke()

    object : SearchBarState by searchBarState {
        val searchState = searchState

        val refreshing =
            searchState.users.isRefreshing ||
                searchState.status.isRefreshing

        fun refresh() {
            scope.launch { searchState.refreshSuspend() }
        }

        fun commitSearch(new: String) {
            searchBarState.setQuery(new)
            searchBarState.addSearchHistory(new)
            searchState.search(new)
        }
    }
}
