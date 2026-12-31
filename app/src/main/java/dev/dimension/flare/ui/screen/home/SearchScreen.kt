package dev.dimension.flare.ui.screen.home

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Robot
import com.itos.coui.menu.couiMenuAnchor
import dev.dimension.flare.R
import dev.dimension.flare.data.datasource.microblog.SearchTabKind
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.common.plus
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.SearchAccountChipsRow
import dev.dimension.flare.ui.component.SearchBar
import dev.dimension.flare.ui.component.SearchBarState
import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.component.SearchTabBar
import dev.dimension.flare.ui.component.normalizeSearchQuery
import dev.dimension.flare.ui.component.platform.isBigScreen
import dev.dimension.flare.ui.component.searchBarPresenter
import dev.dimension.flare.ui.component.searchContent
import dev.dimension.flare.ui.component.searchTabBarContainerColor
import dev.dimension.flare.ui.component.shouldShowSearchAccountChipsInTopBar
import dev.dimension.flare.ui.component.shouldShowSearchTabBar
import dev.dimension.flare.ui.component.status.CompactGalleryRecommendationGridCells
import dev.dimension.flare.ui.component.status.LazyStatusVerticalStaggeredGrid
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.home.SearchPresenter
import dev.dimension.flare.ui.presenter.home.SearchState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun SearchScreen(
    initialQuery: String,
    accountType: AccountType,
    onAskAiClick: (String?) -> Unit,
    scopePrefix: String? = null,
) {
    val state by producePresenter("search_${accountType}_${scopePrefix.orEmpty()}_$initialQuery") {
        presenter(
            accountType,
            initialQuery,
            scopePrefix,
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
            val accountsCount =
                state.searchState.accounts
                    .takeSuccess()
                    ?.size
                    ?: 0
            val showAccountChips =
                shouldShowSearchAccountChipsInTopBar(
                    isBigScreen = isBigScreen,
                    canSwitchAccount = accountsCount > 1,
                )
            val showSearchTabBar =
                shouldShowSearchTabBar(
                    tabCount = state.searchState.tabs.size,
                    filterCount = state.searchState.selectedTabFilters.size,
                )
            val topBarContainerColor = searchTabBarContainerColor()
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .let {
                            if (showAccountChips && !showSearchTabBar) it.background(topBarContainerColor) else it
                        },
            ) {
                SearchBar(
                    state = state,
                    committedQuery = state.searchState.query,
                    canSearch = !state.searchState.isSearchUnavailable,
                    accountType = state.searchState.selectedAccountType,
                    onSearch = {
                        state.commitSearch(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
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
                if (showAccountChips) {
                    SearchAccountChipsRow(
                        accounts = state.searchState.accounts,
                        selectedAccountKey = state.searchState.selectedAccount?.key,
                        onSelectAccount = state.searchState::setAccount,
                        bottomPadding = if (showSearchTabBar) 0.dp else 4.dp,
                    )
                }
                SearchTabBar(state = state.searchState)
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
                if (state.selectedTabKind == SearchTabKind.Gallery) {
                    LazyVerticalStaggeredGrid(
                        columns = CompactGalleryRecommendationGridCells,
                        state = lazyListState,
                        contentPadding =
                            contentPadding +
                                PaddingValues(
                                    start = screenHorizontalPadding,
                                    end = screenHorizontalPadding,
                                    top = 8.dp,
                                    bottom = 8.dp,
                                ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        searchContent(
                            state = state.searchState,
                            showControls = false,
                            onSelectHashtag = state::commitSearch,
                            onUserClick = { state.searchState.recordSelectedUserByKey(it.key) },
                        )
                    }
                } else {
                    LazyStatusVerticalStaggeredGrid(
                        state = lazyListState,
                        contentPadding = contentPadding,
                    ) {
                        searchContent(
                            state = state.searchState,
                            showControls = false,
                            onSelectHashtag = state::commitSearch,
                            onUserClick = { state.searchState.recordSelectedUserByKey(it.key) },
                        )
                    }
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
    scopePrefix: String?,
): SearchScreenState {
    val scope = rememberCoroutineScope()
    val normalizedPrefix = normalizeSearchQuery(scopePrefix.orEmpty()).takeIf { it.isNotEmpty() }
    val scopedInitialQuery =
        listOfNotNull(normalizedPrefix, normalizeSearchQuery(initialQuery).takeIf { it.isNotEmpty() })
            .joinToString(" ")
    val searchState =
        remember(scopedInitialQuery, accountType) {
            SearchPresenter(accountType = accountType, scopedInitialQuery)
        }.invoke()
    val searchBarState =
        searchBarPresenter(
            initialQuery = initialQuery,
            accountType = searchState.selectedAccountType,
        )
    return createSearchScreenState(
        searchBarState = searchBarState,
        searchState = searchState,
        scope = scope,
        scopePrefix = normalizedPrefix,
    )
}

internal interface SearchScreenState : SearchBarState {
    val searchState: SearchState
    val selectedTabKind: SearchTabKind?
    val refreshing: Boolean

    fun selectTab(tabId: String)

    fun selectFilter(filterId: String)

    fun refresh()

    fun commitSearch(new: String)
}

internal fun createSearchScreenState(
    searchBarState: SearchBarState,
    searchState: SearchState,
    scope: CoroutineScope,
    scopePrefix: String? = null,
): SearchScreenState =
    object :
        SearchScreenState,
        SearchBarState by searchBarState {
        override val searchState: SearchState
            get() = searchState

        override val selectedTabKind: SearchTabKind?
            get() = searchState.selectedTabKind

        override val refreshing: Boolean
            get() = searchState.isRefreshing

        override fun selectTab(tabId: String) {
            searchState.selectTab(tabId)
        }

        override fun selectFilter(filterId: String) {
            searchState.selectFilter(filterId)
        }

        override fun refresh() {
            scope.launch { searchState.refreshSuspend() }
        }

        override fun commitSearch(new: String) {
            val normalized = normalizeSearchQuery(new)
            val effective =
                listOfNotNull(scopePrefix, normalized.takeIf { it.isNotEmpty() }).joinToString(" ")
            if (effective.isEmpty()) return
            searchBarState.setQuery(normalized)
            if (normalized.isNotEmpty()) searchBarState.recordKeyword(normalized)
            searchState.search(effective)
        }
    }
