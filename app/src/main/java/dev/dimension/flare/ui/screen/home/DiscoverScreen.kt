package dev.dimension.flare.ui.screen.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.MagnifyingGlass
import compose.icons.fontawesomeicons.solid.Robot
import compose.icons.fontawesomeicons.solid.User
import com.itos.coui.menu.couiMenuAnchor
import dev.dimension.flare.R
import dev.dimension.flare.common.isEmpty
import dev.dimension.flare.common.isLoading
import dev.dimension.flare.common.isRefreshing
import dev.dimension.flare.common.isSuccess
import dev.dimension.flare.common.onSuccess
import dev.dimension.flare.data.datasource.microblog.SearchTabKind
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.ui.common.items
import dev.dimension.flare.ui.common.plus
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.TabIcon
import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.SearchAccountChipsRow
import dev.dimension.flare.ui.component.SearchBar
import dev.dimension.flare.ui.component.SearchBarState
import dev.dimension.flare.ui.component.SearchTabBar
import dev.dimension.flare.ui.component.formatHashtagSubtitle
import dev.dimension.flare.ui.component.normalizeSearchQuery
import dev.dimension.flare.ui.component.placeholder
import dev.dimension.flare.ui.component.platform.isBigScreen
import dev.dimension.flare.ui.component.searchBarPresenter
import dev.dimension.flare.ui.component.searchContent
import dev.dimension.flare.ui.component.searchTabBarContainerColor
import dev.dimension.flare.ui.component.shouldShowSearchAccountChipsInTopBar
import dev.dimension.flare.ui.component.shouldShowSearchTabBar
import dev.dimension.flare.ui.component.status.AdaptiveOutlinedCard
import dev.dimension.flare.ui.component.status.CommonStatusHeaderComponent
import dev.dimension.flare.ui.component.status.CompactGalleryRecommendationGridCells
import dev.dimension.flare.ui.component.status.LazyStatusVerticalStaggeredGrid
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.component.status.UserPlaceholder
import dev.dimension.flare.ui.component.status.pagingError
import dev.dimension.flare.ui.component.status.status
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.home.DiscoverPresenter
import dev.dimension.flare.ui.presenter.home.DiscoverState
import dev.dimension.flare.ui.presenter.home.SearchState
import dev.dimension.flare.ui.presenter.home.rememberDiscoverSearchState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DiscoverScreen(onAskAiClick: (String?) -> Unit) {
    val state by producePresenter("discover") { discoverPresenter() }
    val lazyListState = rememberLazyStaggeredGridState()
    val isBigScreen = isBigScreen()
    val showAskAi = LocalTimelineAppearance.current.aiConfig.agent
    RegisterTabCallback(
        lazyListState = lazyListState,
        onRefresh = {
            state.refresh()
        },
    )
    BackHandler(enabled = state.isInSearchMode) {
        state.clearSearch()
    }
    FlareScaffold(
        topBar = {
            val showAccountChips =
                shouldShowSearchAccountChipsInTopBar(
                    isBigScreen = isBigScreen,
                    canSwitchAccount = state.canSwitchAccount,
                )
            val showSearchTabBar =
                state.isInSearchMode &&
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
                    onClearSearch = {
                        state.clearSearch()
                    },
                    canSearch = state.canSearch,
                    accountType = state.selectedAccountType,
                    // 发现页顶部搜索栏左右内边距归零（贴屏幕边）。
                    horizontalPadding = 0.dp,
                    onSearch = {
                        state.commitSearch(it)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon =
                        if (!isBigScreen && (state.selectedAccount != null || state.canSwitchAccount)) {
                            {
                                state.accounts.onSuccess { accounts ->
                                    var showMenu by remember { mutableStateOf(false) }
                                    val account = state.selectedAccount
                                    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
                                    // 第 4 项：右上角与首页左上角同款——凝光圆钮 + 当前账号头像，
                                    // 不再显示平台文字胶囊；多账号时点按弹出账号列表。
                                    val profile = accounts.firstOrNull { it.key == account?.key } ?: account
                                    dev.dimension.flare.ui.component.CouiAvatarTopBarButton(
                                        onClick = {
                                            if (state.canSwitchAccount) {
                                                menuAnchor.open { showMenu = true }
                                            }
                                        },
                                        contentDescription = account?.let { platformDisplayName(it.platformId) } ?: stringResource(R.string.home_tab_discover_title),
                                        modifier =
                                            Modifier
                                                .couiMenuAnchor(menuAnchor)
                                                // 第 7 项：头像按钮距屏幕右缘 16dp。
                                                .padding(end = 16.dp),
                                    ) {
                                        // 第 2 项：按钮内改为对应平台矢量图（不再显示账号头像 / 选项卡图标）。
                                        // 插件账号的 platformIcon 是选项卡图标（FavIcon/Url），按平台 ID 回退到品牌矢量图，
                                        // 与帖子卡片、菜单、发现页列表保持同一套图标。
                                        val platformIcon =
                                            when (val type = (profile?.platformIcon ?: account?.platformIcon)) {
                                                is dev.dimension.flare.data.model.IconType.Material -> type.icon.toImageVector()
                                                is dev.dimension.flare.data.model.IconType.Mixed -> type.icon.toImageVector()
                                                else -> pluginPlatformIcon(profile?.platformId ?: account?.platformId.orEmpty())
                                            }
                                        if (platformIcon != null) {
                                            FAIcon(
                                                imageVector = platformIcon,
                                                contentDescription = account?.let { platformDisplayName(it.platformId) },
                                                modifier = Modifier.size(22.dp),
                                            )
                                        } else {
                                            FAIcon(
                                                imageVector = FontAwesomeIcons.Solid.User,
                                                contentDescription = stringResource(R.string.home_tab_discover_title),
                                            )
                                        }
                                    }
                                    // 账号列表统一为 CouiChoiceMenu（与首页左上角同款玻璃浮层）：
                                    // 条目不带头像，账号 ID 以「平台名 · 账号名」展示。
                                    dev.dimension.flare.ui.component.CouiChoiceMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false },
                                        items =
                                            accounts.map { profile ->
                                                // 第 7 项：菜单只保留平台图标 + 平台名称，不再带账号 ID。
                                                profile.key.toString() to platformDisplayName(profile.platformId)
                                            },
                                        selectedKey = account?.key.toString(),
                                        onSelect = { key ->
                                            accounts.firstOrNull { it.key.toString() == key }?.let {
                                                state.setAccount(it)
                                            }
                                        },
                                        anchor = menuAnchor,
                                        // 第 7 项：插件平台的图标可能是 FavIcon/Url 或 Mixed，
                                        // 菜单只接受 ImageVector，按 platformId 回退到内置矢量品牌图标；
                                        // 同时保证每条都有图标，文字与图标才能水平中线对齐。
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
                        accounts = state.accounts,
                        selectedAccountKey = state.selectedAccountKey,
                        onSelectAccount = state::setAccount,
                        bottomPadding = if (showSearchTabBar) 0.dp else 4.dp,
                    )
                }
                if (state.isInSearchMode) {
                    SearchTabBar(state = state.searchState)
                }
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
                if (state.isInSearchMode && state.selectedTabKind == SearchTabKind.Gallery) {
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
                        if (state.isInSearchMode) {
                            searchContent(
                                state = state.searchState,
                                showControls = false,
                                onSelectHashtag = state::commitSearch,
                                onUserClick = { state.searchState.recordSelectedUserByKey(it.key) },
                            )
                        } else {
                            if (state.hasNoRecommendations) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    ListEmptyView(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                        text = stringResource(R.string.empty_discover),
                                        icon = FontAwesomeIcons.Solid.MagnifyingGlass,
                                    )
                                }
                            }
                            if (state.users.isLoading || state.users.isSuccess()) {
                                item(
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    ListItem(
                                        colors =
                                            ListItemDefaults
                                                .colors(
                                                    containerColor = Color.Transparent,
                                                ),
                                        elevation = ListItemDefaults.elevation(),
                                        content = {
                                            Text(text = stringResource(R.string.discover_users))
                                        },
                                    )
                                }
                                item(
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier =
                                            Modifier
                                                .let {
                                                    if (!isBigScreen &&
                                                        LocalTimelineAppearance.current.timelineDisplayMode == TimelineDisplayMode.Plain
                                                    ) {
                                                        it.padding(horizontal = screenHorizontalPadding)
                                                    } else {
                                                        it
                                                    }
                                                },
                                    ) {
                                        items(
                                            state.users,
                                            loadingContent = {
                                                AdaptiveOutlinedCard(
                                                    modifier =
                                                        Modifier
                                                            .width(256.dp),
                                                ) {
                                                    UserPlaceholder(
                                                        modifier = Modifier.padding(8.dp),
                                                    )
                                                }
                                            },
                                        ) { item ->
                                            AdaptiveOutlinedCard(
                                                modifier =
                                                    Modifier
                                                        .width(256.dp),
                                            ) {
                                                CommonStatusHeaderComponent(
                                                    modifier = Modifier.padding(8.dp),
                                                    data = item,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            pagingError(state.users)
                            state.hashtags.onSuccess {
                                item(
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    ListItem(
                                        colors =
                                            ListItemDefaults
                                                .colors(
                                                    containerColor = Color.Transparent,
                                                ),
                                        elevation = ListItemDefaults.elevation(),
                                        content = {
                                            Text(text = stringResource(R.string.discover_hashtags))
                                        },
                                    )
                                }
                                item(
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier =
                                            Modifier
                                                .let {
                                                    if (!isBigScreen &&
                                                        LocalTimelineAppearance.current.timelineDisplayMode == TimelineDisplayMode.Plain
                                                    ) {
                                                        it.padding(horizontal = screenHorizontalPadding)
                                                    } else {
                                                        it
                                                    }
                                                },
                                    ) {
                                        repeat(
                                            itemCount,
                                        ) {
                                            val hashtag = get(it)
                                            AdaptiveOutlinedCard(
                                                modifier =
                                                    Modifier
                                                        .clickable(enabled = state.canSearch && hashtag != null) {
                                                            hashtag?.searchContent?.let { query ->
                                                                state.commitSearch(query)
                                                            }
                                                        },
                                            ) {
                                                Column(
                                                    modifier =
                                                        Modifier
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                ) {
                                                    if (hashtag != null) {
                                                        Text(
                                                            text = hashtag.hashtag,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        val subtitle = formatHashtagSubtitle(hashtag)
                                                        if (subtitle != null) {
                                                            Text(
                                                                text = subtitle,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "Lorem Ipsum is simply dummy text",
                                                            modifier =
                                                                Modifier.placeholder(
                                                                    true,
                                                                ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            pagingError(state.hashtags)
                            if (!state.status.isEmpty) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        elevation = ListItemDefaults.elevation(),
                                        content = { Text(text = stringResource(R.string.discover_status)) },
                                    )
                                }
                                status(state.status)
                            }
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun discoverPresenter(): DiscoverScreenState {
    val scope = rememberCoroutineScope()
    val state = remember { DiscoverPresenter() }.invoke()
    val searchState = rememberDiscoverSearchState(state)
    val searchBarState = searchBarPresenter(accountType = state.selectedAccountType)
    return createDiscoverScreenState(
        discoverState = state,
        searchBarState = searchBarState,
        searchState = searchState,
        scope = scope,
    )
}

internal interface DiscoverScreenState :
    DiscoverState,
    SearchBarState {
    val searchState: SearchState
    val isInSearchMode: Boolean
    val selectedTabKind: SearchTabKind?
    val refreshing: Boolean

    fun selectTab(tabId: String)

    fun selectFilter(filterId: String)

    fun refresh()

    fun commitSearch(new: String)

    fun clearSearch()
}

internal fun createDiscoverScreenState(
    discoverState: DiscoverState,
    searchBarState: SearchBarState,
    searchState: SearchState,
    scope: CoroutineScope,
): DiscoverScreenState =
    object :
        DiscoverScreenState,
        DiscoverState by discoverState,
        SearchBarState by searchBarState {
        override val searchState: SearchState
            get() = searchState

        override val isInSearchMode: Boolean
            get() = searchState.searching

        override val selectedTabKind: SearchTabKind?
            get() = searchState.selectedTabKind

        override val refreshing: Boolean
            get() =
                if (!isInSearchMode) {
                    discoverState.users.isRefreshing ||
                        discoverState.status.isRefreshing ||
                        discoverState.hashtags.isRefreshing
                } else {
                    searchState.isRefreshing
                }

        override fun selectTab(tabId: String) {
            searchState.selectTab(tabId)
        }

        override fun selectFilter(filterId: String) {
            searchState.selectFilter(filterId)
        }

        override fun refresh() {
            if (!discoverState.isAccountReady) return
            if (isInSearchMode) {
                scope.launch { searchState.refreshSuspend() }
            } else {
                scope.launch { discoverState.refreshSuspend() }
            }
        }

        override fun commitSearch(new: String) {
            val normalized = normalizeSearchQuery(new)
            if (normalized.isEmpty()) {
                clearSearch()
                return
            }
            searchBarState.setQuery(normalized)
            searchBarState.recordKeyword(normalized)
            searchState.search(normalized)
        }

        override fun clearSearch() {
            searchBarState.setQuery("")
            searchState.search("")
        }
    }


/** 插件账号（酷安/哔哩哔哩/YouTube/GitHub 等）的菜单品牌图标兜底。 */
internal fun pluginPlatformIcon(platformId: String): androidx.compose.ui.graphics.vector.ImageVector? =
    when {
        // 通用兜底：插件 platformId 通常包含品牌名，这里覆盖已接入的平台；
        // 保证「设置矢量图」的插件在选项卡、菜单、帖子角标里都能拿到品牌图标。
        platformId.contains("mastodon", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Mastodon.toImageVector()
        platformId.contains("misskey", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Misskey.toImageVector()
        platformId.contains("bluesky", ignoreCase = true) || platformId.contains("bsky", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Bluesky.toImageVector()
        platformId.contains("nostr", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Nostr.toImageVector()
        platformId.contains("weibo", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Weibo.toImageVector()
        platformId.contains("fanbox", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Fanbox.toImageVector()
        platformId.contains("x.com", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.X.toImageVector()
        platformId.contains("douyin", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Douyin.toImageVector()
        platformId.contains("kuaishou", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Kuaishou.toImageVector()
        platformId.contains("coolapk", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Coolapk.toImageVector()
        platformId.contains("bilibili", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Bilibili.toImageVector()
        platformId.contains("youtube", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.YouTube.toImageVector()
        platformId.contains("github", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.GitHub.toImageVector()
        platformId.contains("telegram", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Telegram.toImageVector()
        platformId.contains("pixiv", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Pixiv.toImageVector()
        platformId.contains("furrygames", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.GameConsole.toImageVector()
        platformId.contains("myal", ignoreCase = true) ->
            dev.dimension.flare.ui.model.UiIcon.Android.toImageVector()
        else -> null
    }
