package dev.dimension.flare.ui.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExpandedDockedSearchBar
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Check
import compose.icons.fontawesomeicons.solid.ChevronDown
import compose.icons.fontawesomeicons.solid.ClockRotateLeft
import compose.icons.fontawesomeicons.solid.Hashtag
import compose.icons.fontawesomeicons.solid.MagnifyingGlass
import compose.icons.fontawesomeicons.solid.Xmark
import dev.dimension.flare.R
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.onLoading
import dev.dimension.flare.common.onSuccess
import dev.dimension.flare.data.datasource.microblog.SearchTabFilterOption
import dev.dimension.flare.data.datasource.microblog.SearchTabKind
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.platform.isCompatScreen
import dev.dimension.flare.ui.component.status.AdaptiveCard
import dev.dimension.flare.ui.component.status.CommonStatusHeaderComponent
import dev.dimension.flare.ui.component.status.GalleryTimelineItem
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.component.status.UserPlaceholder
import dev.dimension.flare.ui.component.status.appendStateUI
import dev.dimension.flare.ui.component.status.pagingError
import dev.dimension.flare.ui.component.status.status
import dev.dimension.flare.ui.model.ClickContext
import dev.dimension.flare.ui.model.UiHashtag
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.home.SearchState
import dev.dimension.flare.ui.presenter.home.SearchSuggestionsPresenter
import dev.dimension.flare.ui.presenter.home.SearchSuggestionsState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.isLightTheme
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import androidx.compose.material3.SearchBarState as MaterialSearchBarState
import dev.dimension.flare.ui.component.Text as FlareText
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import android.os.Build
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.shape.CouiCapsuleShape
import dev.dimension.flare.common.ImmutableListWrapper
import dev.dimension.flare.common.isEmpty
import dev.dimension.flare.ui.model.UiSearchHistory
import dev.dimension.flare.ui.presenter.home.SearchHistoryPresenter
import dev.dimension.flare.ui.presenter.home.SearchHistoryState
import kotlinx.coroutines.delay

internal val DockedSearchBarMaxWidth: Dp = 720.dp

internal fun shouldUseDockedSearchBar(isCompactScreen: Boolean): Boolean = !isCompactScreen

internal fun shouldSyncCollapsedSearchQuery(
    currentValue: SearchBarValue,
    targetValue: SearchBarValue,
): Boolean = currentValue == SearchBarValue.Collapsed && targetValue == SearchBarValue.Collapsed

internal fun resolveQueryAfterSearchBarCollapse(committedQuery: String): String = normalizeSearchQuery(committedQuery)

internal fun shouldShowClearSearchButton(draftQuery: CharSequence): Boolean = draftQuery.isNotEmpty()

internal fun shouldShowSearchAccountChipsInTopBar(
    isBigScreen: Boolean,
    canSwitchAccount: Boolean,
): Boolean = isBigScreen && canSwitchAccount

internal fun shouldShowRecentSuggestions(
    hasDraft: Boolean,
    hasRemoteSuggestions: Boolean,
): Boolean = !hasDraft || !hasRemoteSuggestions

internal fun shouldUseSurfaceForSearchTabBar(
    displayMode: TimelineDisplayMode,
    isLightTheme: Boolean,
    isCompactScreen: Boolean,
): Boolean = displayMode == TimelineDisplayMode.Plain && isLightTheme && isCompactScreen

@Composable
internal fun searchTabBarContainerColor(): Color =
    if (
        shouldUseSurfaceForSearchTabBar(
            displayMode = LocalTimelineAppearance.current.timelineDisplayMode,
            isLightTheme = isLightTheme(),
            isCompactScreen = isCompatScreen(),
        )
    ) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.background
    }

internal fun shouldShowSearchTabStrip(tabCount: Int): Boolean = tabCount > 1

internal fun shouldShowSearchFilterMenu(filterCount: Int): Boolean = filterCount > 1

internal fun shouldShowSearchTabBar(
    tabCount: Int,
    filterCount: Int,
): Boolean = shouldShowSearchTabStrip(tabCount) || shouldShowSearchFilterMenu(filterCount)

internal fun resolveSelectedSearchFilter(
    filters: List<SearchTabFilterOption>,
    selectedFilterId: String?,
): SearchTabFilterOption? = filters.firstOrNull { it.id == selectedFilterId } ?: filters.firstOrNull()

internal fun normalizeSearchQuery(raw: CharSequence): String = raw.toString().trim()

internal fun formatHashtagSubtitle(hashtag: UiHashtag): String? {
    val subtitle = hashtag.description?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val title = hashtag.hashtag.trim()
    if (subtitle.equals(title, ignoreCase = true)) return null
    val bareTag = title.trimStart('#').trim()
    if (bareTag.isNotEmpty() && subtitle.equals(bareTag, ignoreCase = true)) return null
    val searchContent = hashtag.searchContent.trim()
    if (searchContent.isNotEmpty() && subtitle.equals(searchContent, ignoreCase = true)) return null
    return subtitle
}

@Composable
internal fun SearchBar(
    state: SearchBarState,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    committedQuery: String = "",
    onClearSearch: (() -> Unit)? = null,
    canSearch: Boolean = true,
    accountType: AccountType? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    historyFloatingActionButton: @Composable (() -> Unit)? = null,
    /** 搜索区左右内边距：发现页要求 0dp（贴屏幕边），其余页面保持 16dp。 */
    horizontalPadding: androidx.compose.ui.unit.Dp = screenHorizontalPadding,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(accountType) {
        if (accountType != null) {
            state.updateAccountType(accountType)
        }
    }
    SearchContent(
        onSearch = { rawQuery ->
            val normalized = normalizeSearchQuery(rawQuery)
            if (normalized.isEmpty()) {
                if (onClearSearch != null && resolveQueryAfterSearchBarCollapse(committedQuery).isNotEmpty()) {
                    onClearSearch()
                    keyboardController?.hide()
                }
                return@SearchContent
            }
            if (!canSearch) return@SearchContent
            onSearch.invoke(normalized)
            state.setQuery(normalized)
            keyboardController?.hide()
        },
        historyState = state.searchHistories,
        modifier = modifier,
        onDelete = {
            state.deleteSearchHistory(it)
        },
        queryTextState = state.queryTextState,
        trailingIcon = trailingIcon,
        horizontalPadding = horizontalPadding,
        historyFloatingActionButton = historyFloatingActionButton,
    )
}

/**
 * COUI 搜索框：直接使用 COUI 组件库的 `com.itos.coui.search.SearchBar`（图三原版样式）——
 * 凝光浮动材质、轮廓光、阴影、按压/跟手动效、展开后的取消胶囊全部由库实现。
 * 无采样源或低版本时回退到旧的玻璃胶囊实现（LegacySearchContent）。
 */
@Suppress("DEPRECATION")
@Composable
private fun SearchContent(
    historyState: UiState<ImmutableListWrapper<UiSearchHistory>>,
    onDelete: (UiSearchHistory) -> Unit,
    queryTextState: TextFieldState,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    historyFloatingActionButton: @Composable (() -> Unit)? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = screenHorizontalPadding,
) {
    val backdrop = LocalFlareCouiBackdrop.current
    if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        CouiSearchContent(
            historyState = historyState,
            onDelete = onDelete,
            queryTextState = queryTextState,
            onSearch = onSearch,
            modifier = modifier,
            trailingIcon = trailingIcon,
            historyFloatingActionButton = historyFloatingActionButton,
            backdrop = backdrop,
            horizontalPadding = horizontalPadding,
        )
    } else {
        LegacySearchContent(
            historyState = historyState,
            onDelete = onDelete,
            queryTextState = queryTextState,
            onSearch = onSearch,
            modifier = modifier,
            trailingIcon = trailingIcon,
            historyFloatingActionButton = historyFloatingActionButton,
        )
    }
}

/** COUI 库 SearchBar 版搜索区。 */
@Composable
private fun CouiSearchContent(
    historyState: UiState<ImmutableListWrapper<UiSearchHistory>>,
    onDelete: (UiSearchHistory) -> Unit,
    queryTextState: TextFieldState,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    historyFloatingActionButton: @Composable (() -> Unit)? = null,
    backdrop: com.itos.coui.backdrop.CouiBackdrop,
    horizontalPadding: androidx.compose.ui.unit.Dp = screenHorizontalPadding,
) {
    val focusManager = LocalFocusManager.current
    // 展开状态由宿主持有；库通过 rememberCouiSearchBarState(expanded) 同步内部动画通道。
    var expanded by remember { mutableStateOf(false) }
    // 历史记录弹层：展开且尚未输入时显示（与旧行为一致）。
    var historyVisible by remember { mutableStateOf(false) }
    val searchScope = rememberCoroutineScope()
    val searchActivity = LocalContext.current as? ComponentActivity
    // 系统返回手势：先收起历史胶囊（播完退场），再把这次返回交回导航退回首页。
    BackHandler(enabled = historyVisible) {
        historyVisible = false
        searchScope.launch {
            delay(240)
            searchActivity?.onBackPressedDispatcher?.onBackPressed()
        }
    }
    LaunchedEffect(queryTextState.text) {
        if (queryTextState.text.isNotEmpty()) historyVisible = false
    }
    androidx.compose.foundation.layout.Column(modifier = modifier.fillMaxWidth()) {
        // 关键：库 SearchBar 的 systemMaterial 自带 blurRadius=0，模糊来自 backdrop 本身
        // 必须已是「顶栏渐进模糊后的 destination 层」（LocalCouiToolbarBackdrop），而不能用
        // 未模糊的正文 backdrop——否则搜索胶囊内部看不到任何模糊（用户反复反馈的问题）。
        // 用 TopAppBarSurface 建立顶栏效果作用域：它创建 destination = rememberCouiBackdrop
        // (parent=正文)，把正文渐进模糊后录进该层，并提供 LocalCouiToolbarBackdrop。
        // 库 SearchBar 的 backdrop 默认取 LocalCouiToolbarBackdrop，于是获得真实模糊。
        com.itos.coui.topappbar.TopAppBarSurface(
            backdrop = backdrop,
            backgroundAlpha = 1f,
            dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
        ) {
            androidx.compose.foundation.layout.Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        // 顶栏槽位由本组件自行处理状态栏内边距（原 Material SearchBar 内部已包含）。
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = horizontalPadding, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val couiState = com.itos.coui.search.rememberCouiSearchBarState(expanded = expanded)
                com.itos.coui.search.SearchBar(
                    state = couiState,
                    query = queryTextState.text.toString(),
                    onQueryChange = { new ->
                        queryTextState.edit {
                            delete(0, length)
                            append(new)
                        }
                    },
                    onExpandedChange = { value ->
                        expanded = value
                        historyVisible = value
                    },
                    placeholder = stringResource(R.string.discover_search_placeholder),
                    cancelText = stringResource(R.string.agent_ui_cancel),
                    clearDescription = stringResource(R.string.delete),
                    dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                    // 不传 backdrop：让库用 TopAppBarSurface 提供的 LocalCouiToolbarBackdrop
                    // （已含渐进模糊的 destination），themeTint 沿用库默认材质染色。
                    onSearch = {
                        val query = queryTextState.text.toString()
                        if (query.isNotBlank()) {
                            onSearch(query)
                            historyVisible = false
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                trailingIcon?.let {
                    // 让右上角头像按钮落在顶栏效果作用域内（否则会回退成普通 IconButton，
                    // 看起来"还是旧的"）。搜索栏内部已由 TopAppBarSurface 提供 COUI 采样源。
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalFlareCouiToolbarScope provides true,
                        LocalFlareToolbarBackdrop provides backdrop,
                    ) {
                        Box(modifier = Modifier.padding(start = 4.dp)) { it() }
                    }
                }
            }
        }
        HistoryPopup(
            visible = historyVisible && queryTextState.text.isEmpty(),
            historyState = historyState,
                onDelete = onDelete,
                onPick = {
                    onSearch(it)
                    historyVisible = false
                    focusManager.clearFocus()
                },
                onDismiss = { historyVisible = false },
            historyFloatingActionButton = historyFloatingActionButton,
        )
    }
}

/** 旧玻璃胶囊实现（无采样源 / 低版本回退）。 */
@Suppress("DEPRECATION")
@Composable
private fun LegacySearchContent(
    historyState: UiState<ImmutableListWrapper<UiSearchHistory>>,
    onDelete: (UiSearchHistory) -> Unit,
    queryTextState: TextFieldState,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    historyFloatingActionButton: @Composable (() -> Unit)? = null,
) {
    val backdrop = LocalFlareCouiBackdrop.current
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    val focusManager = LocalFocusManager.current
    var showHistory by remember { mutableStateOf(false) }
    val legacyScope = rememberCoroutineScope()
    val legacyActivity = LocalContext.current as? ComponentActivity
    BackHandler(enabled = showHistory) {
        showHistory = false
        legacyScope.launch {
            delay(240)
            legacyActivity?.onBackPressedDispatcher?.onBackPressed()
        }
    }
    LaunchedEffect(queryTextState.text) {
        if (queryTextState.text.isNotEmpty()) showHistory = false
    }
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                // 顶栏槽位由本组件自行处理状态栏内边距（原 Material SearchBar 内部已包含）。
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = screenHorizontalPadding, vertical = 8.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .flareGlassSurface(
                        backdrop = backdrop,
                        isDark = isDark,
                        shape = androidx.compose.foundation.shape.CircleShape,
                        // 与首页 COUI 菜单（图一）完全同款材质：60dp 模糊 + 凝光轮廓光。
                        blur = 60.dp,
                        tintColor = if (isDark) Color(0xB31E1E1E) else Color(0x99FFFFFF),
                        edgeColor = if (isDark) Color(0x3FFFFFFF) else Color(0x59FFFFFF),
                    ).clip(androidx.compose.foundation.shape.CircleShape)
                    .clickable { showHistory = true }
                    .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.MagnifyingGlass,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = queryTextState.text.toString(),
                onValueChange = { new ->
                    queryTextState.edit {
                        delete(0, length)
                        append(new)
                    }
                },
                modifier =
                    Modifier
                        .weight(1f)
                        .onFocusChanged {
                            if (it.isFocused) showHistory = true
                        },
                textStyle =
                    MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions =
                    KeyboardActions(
                        onSearch = {
                            val query = queryTextState.text.toString()
                            if (query.isNotBlank()) {
                                onSearch(query)
                                showHistory = false
                                focusManager.clearFocus()
                            }
                        },
                    ),
                singleLine = true,
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (queryTextState.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.discover_search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            trailingIcon?.invoke()
            if (queryTextState.text.isNotEmpty()) {
                IconButton(
                    onClick = {
                        queryTextState.edit { delete(0, queryTextState.text.length) }
                    },
                ) {
                    FAIcon(
                        imageVector = FontAwesomeIcons.Solid.Xmark,
                        contentDescription = stringResource(R.string.delete),
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HistoryPopup(
            visible = showHistory,
            historyState = historyState,
                onDelete = onDelete,
                onPick = {
                    onSearch(it)
                    showHistory = false
                    focusManager.clearFocus()
                },
            onDismiss = { showHistory = false },
            historyFloatingActionButton = historyFloatingActionButton,
        )
    }
}

/** 历史记录玻璃弹层：与首页账号菜单同款列表样式（52dp 条目、无图标、玻璃底）。 */
@Composable
private fun HistoryPopup(
    visible: Boolean,
    historyState: UiState<ImmutableListWrapper<UiSearchHistory>>,
    onDelete: (UiSearchHistory) -> Unit,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    historyFloatingActionButton: (@Composable () -> Unit)? = null,
) {
    val backdrop = LocalFlareCouiBackdrop.current
    val isDark = com.itos.coui.theme.LocalCouiDarkTheme.current == true
    // 弹层必须落在搜索胶囊下方：搜索胶囊自身先吃了状态栏 inset（约 30-40dp）再加 56dp 高度，
    // 之前的固定 56dp 偏移会让历史记录列表直接压在搜索栏上。
    val statusBarPx =
        WindowInsets.statusBars
            .getTop(androidx.compose.ui.platform.LocalDensity.current)
    Popup(
        alignment = Alignment.TopStart,
        offset = IntOffset(0, statusBarPx + with(LocalDensity.current) { 64.dp.roundToPx() }),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter =
                fadeIn(animationSpec = tween(220)) +
                    expandVertically(animationSpec = tween(260), expandFrom = Alignment.Top),
            exit =
                fadeOut(animationSpec = tween(160)) +
                    shrinkVertically(animationSpec = tween(200), shrinkTowards = Alignment.Top),
        ) {
        // 第 3 项：去掉整块背景卡片，历史胶囊直接浮在页面上，只保留每颗胶囊自身材质。
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
        ) {
            val history = (historyState as? UiState.Success)?.data
            if (history == null || history.size == 0) {
                Text(
                    text = stringResource(R.string.empty_search_history),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                )
            } else {
                // 第 4 项：历史记录改为可换行的小胶囊；胶囊自身采样搜索弹层背景做模糊，
                // 保留左侧删除键，并用 flareGlassSurface 的边缘描光提供轮廓光。
                Column(
                    modifier =
                        Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (0 until minOf(history.size, 10)).forEach { index ->
                            val item = history[index]
                            Row(
                                modifier =
                                    Modifier
                                        .widthIn(max = 296.dp)
                                        .flareGlassSurface(
                                            backdrop = backdrop,
                                            isDark = isDark,
                                            shape = CouiCapsuleShape,
                                            blur = 24.dp,
                                            tintColor = if (isDark) Color(0x33FFFFFF) else Color(0x4DFFFFFF),
                                            edgeColor = if (isDark) Color(0x40FFFFFF) else Color(0x66FFFFFF),
                                        )
                                        .clickable { onPick(item.keyword) }
                                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.keyword,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                IconButton(
                                    onClick = { onDelete(item) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.Xmark,
                                        contentDescription = stringResource(R.string.delete),
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            historyFloatingActionButton?.let { fab ->
                Box(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = screenHorizontalPadding, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    fab()
                }
            }
        }
        }
    }
}

@Composable
internal fun SearchAccountChipsRow(
    accounts: UiState<ImmutableList<UiProfile>>,
    selectedAccountKey: MicroBlogKey?,
    onSelectAccount: (UiProfile) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 4.dp,
) {
    accounts.onSuccess { accountList ->
        if (accountList.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = screenHorizontalPadding),
                modifier =
                    modifier
                        .fillMaxWidth()
                        .padding(bottom = bottomPadding),
            ) {
                items(
                    items = accountList,
                    key = { it.key.toString() },
                ) { profile ->
                    FilterChip(
                        selected = selectedAccountKey == profile.key,
                        onClick = { onSelectAccount(profile) },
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

@Composable
private fun SuggestionSectionHeader(
    title: String,
    isLoading: Boolean = false,
    onClearClick: (() -> Unit)? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (isLoading) {
            CircularProgressIndicator(
                modifier =
                    Modifier
                        .padding(start = 8.dp)
                        .size(16.dp),
                strokeWidth = 2.dp,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (onClearClick != null) {
            TextButton(onClick = onClearClick) {
                Text(text = stringResource(R.string.search_clear_all))
            }
        }
    }
}

@Composable
private fun SearchRecentKeywordListItem(
    keyword: String,
    canSearch: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(enabled = canSearch, onClick = onClick),
        leadingContent = {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.ClockRotateLeft,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        trailingContent = {
            IconButton(onClick = onDelete) {
                FAIcon(
                    imageVector = FontAwesomeIcons.Solid.Xmark,
                    contentDescription = stringResource(R.string.delete),
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        elevation = ListItemDefaults.elevation(),
        content = {
            Text(
                text = keyword,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun SearchSuggestionUserListItem(
    user: UiProfile,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            AvatarComponent(
                data = user.avatar,
                size = 40.dp,
            )
        },
        supportingContent = {
            Text(
                text = user.handle.display,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent =
            onDelete?.let { delete ->
                {
                    IconButton(onClick = delete) {
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.Xmark,
                            contentDescription = stringResource(R.string.delete),
                        )
                    }
                }
            },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        elevation = ListItemDefaults.elevation(),
        content = {
            RichText(
                text = user.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchTabBar(
    state: SearchState,
    modifier: Modifier = Modifier,
    pillTabs: Boolean = LocalTimelineAppearance.current.timelineDisplayMode != TimelineDisplayMode.Plain,
) {
    if (!shouldShowSearchTabBar(state.tabs.size, state.selectedTabFilters.size)) return
    val showsTabStrip = shouldShowSearchTabStrip(state.tabs.size)
    val showsFilter = shouldShowSearchFilterMenu(state.selectedTabFilters.size)
    val selectedIndex = state.tabs.indexOfFirst { it.id == state.selectedTabId }
    val selectedFilter = resolveSelectedSearchFilter(state.selectedTabFilters, state.selectedFilterId)
    val containerColor = searchTabBarContainerColor()
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(containerColor),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (showsTabStrip) {
                    SecondaryScrollableTabRow(
                        selectedTabIndex = selectedIndex.coerceAtLeast(0),
                        modifier = if (pillTabs) Modifier.padding(vertical = 8.dp) else Modifier,
                        containerColor = Color.Transparent,
                        edgePadding = if (pillTabs) screenHorizontalPadding else 4.dp,
                        minTabWidth = 48.dp,
                        divider = {},
                        indicator = {
                            if (selectedIndex >= 0) {
                                if (pillTabs) {
                                    TabRowIndicator(selectedIndex)
                                } else {
                                    TabRowDefaults.SecondaryIndicator(
                                        modifier = Modifier.tabIndicatorOffset(selectedIndex),
                                        height = 2.dp,
                                    )
                                }
                            }
                        },
                    ) {
                        state.tabs.forEachIndexed { index, tab ->
                            val selected = index == selectedIndex
                            if (pillTabs) {
                                PillTab(
                                    title = tab.title,
                                    selected = selected,
                                    onClick = { state.selectTab(tab.id) },
                                )
                            } else {
                                Tab(
                                    selected = selected,
                                    onClick = { state.selectTab(tab.id) },
                                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    text = {
                                        FlareText(
                                            text = tab.title,
                                            style =
                                                MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
            if (showsFilter && selectedFilter != null) {
                var expanded by remember(state.selectedTabId) { mutableStateOf(false) }
                Box(modifier = Modifier.padding(horizontal = 8.dp)) {
                    TextButton(onClick = { expanded = true }) {
                        FlareText(
                            text = selectedFilter.title,
                            modifier = Modifier.widthIn(max = 112.dp),
                        )
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.ChevronDown,
                            contentDescription = stringResource(R.string.search_filter),
                            modifier = Modifier.padding(start = 6.dp).size(10.dp),
                        )
                    }
                    FlareDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                    ) {
                        state.selectedTabFilters.forEach { option ->
                            DropdownMenuItem(
                                text = { FlareText(text = option.title) },
                                trailingIcon =
                                    if (option.id == selectedFilter.id) {
                                        {
                                            FAIcon(
                                                imageVector = FontAwesomeIcons.Solid.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                onClick = {
                                    state.selectFilter(option.id)
                                    expanded = false
                                },
                            )
                        }
                    }
                }
            }
        }
        if (!pillTabs) {
            HorizontalDivider()
        }
    }
}

internal fun LazyStaggeredGridScope.searchContent(
    state: SearchState,
    showControls: Boolean = true,
    onSelectHashtag: (String) -> Unit = state::search,
    onUserClick: (UiProfile) -> Unit = { state.recordSelectedUserByKey(it.key) },
) {
    if (showControls && shouldShowSearchTabBar(state.tabs.size, state.selectedTabFilters.size)) {
        item(key = "search_controls", span = StaggeredGridItemSpan.FullLine) {
            SearchTabBar(state = state)
        }
    }
    if (state.isSearchUnavailable || state.isSelectedTabEmpty) {
        item(key = "search_empty", span = StaggeredGridItemSpan.FullLine) {
            ListEmptyView(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                text = stringResource(if (state.isSearchUnavailable) R.string.search_unavailable else R.string.empty_search_results),
                icon = FontAwesomeIcons.Solid.MagnifyingGlass,
            )
        }
        return
    }
    when (state.selectedTabKind) {
        SearchTabKind.Timeline -> {
            status(state.selectedTimeline)
        }

        SearchTabKind.Gallery -> {
            galleryStatus(state.selectedTimeline)
        }

        SearchTabKind.Users -> {
            searchUsers(
                users = state.selectedUsers,
                onUserClick = onUserClick,
            )
        }

        SearchTabKind.Hashtags -> {
            searchHashtags(
                hashtags = state.selectedHashtags,
                onSelectHashtag = onSelectHashtag,
            )
        }

        null -> {}
    }
}

private fun LazyStaggeredGridScope.galleryStatus(pagingState: PagingState<UiTimelineV2>) {
    pagingState.onSuccess {
        items(
            count = itemCount,
            span = { if (peek(it)?.isPaginationGap == true) StaggeredGridItemSpan.FullLine else StaggeredGridItemSpan.SingleLane },
            key = itemKey { it.stableItemKey },
            contentType = itemContentType { it.itemType },
        ) { index ->
            GalleryTimelineItem(item = get(index), placeholderVariant = index)
        }
        appendStateUI(this)
    }
    pagingError(pagingState)
    pagingState.onLoading {
        items(12) { index ->
            GalleryTimelineItem(item = null, placeholderVariant = index)
        }
    }
}

private fun LazyStaggeredGridScope.searchUsers(
    users: PagingState<UiProfile>,
    onUserClick: (UiProfile) -> Unit,
) {
    users.onSuccess {
        items(
            count = itemCount,
        ) { index ->
            val user = get(index)
            val uriHandler = LocalUriHandler.current
            AdaptiveCard(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .let { cardModifier ->
                            if (user != null) {
                                cardModifier.clickable {
                                    onUserClick(user)
                                    user.onClicked(ClickContext(launcher = uriHandler::openUri))
                                }
                            } else {
                                cardModifier
                            }
                        },
                index = index,
                totalCount = itemCount,
                respectTimelineMode = true,
            ) {
                if (user == null) {
                    UserPlaceholder(modifier = Modifier.padding(12.dp))
                } else {
                    SearchUserCardContent(
                        user = user,
                        onOpenUser = {
                            onUserClick(user)
                            user.onClicked(ClickContext(launcher = uriHandler::openUri))
                        },
                    )
                }
            }
        }
        appendStateUI(this)
    }
    pagingError(users)
    users.onLoading {
        val placeholderCount = 10
        items(placeholderCount) { index ->
            AdaptiveCard(
                index = index,
                totalCount = placeholderCount,
                respectTimelineMode = true,
            ) {
                UserPlaceholder(modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun SearchUserCardContent(
    user: UiProfile,
    onOpenUser: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
    ) {
        CommonStatusHeaderComponent(
            data = user,
            onUserClick = { onOpenUser() },
        )
        val description = user.visibleDescriptions(showOriginal = false).firstOrNull()?.takeUnless { it.isEmpty }
        if (description != null) {
            Spacer(modifier = Modifier.height(6.dp))
            RichText(
                text = description,
                textStyle = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun LazyStaggeredGridScope.searchHashtags(
    hashtags: PagingState<UiHashtag>,
    onSelectHashtag: (String) -> Unit,
) {
    hashtags.onSuccess {
        items(
            count = itemCount,
        ) { index ->
            val hashtag = get(index)
            AdaptiveCard(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .let { cardModifier ->
                            if (hashtag != null) {
                                cardModifier.clickable {
                                    onSelectHashtag(hashtag.searchContent.ifBlank { hashtag.hashtag })
                                }
                            } else {
                                cardModifier
                            }
                        },
                index = index,
                totalCount = itemCount,
                respectTimelineMode = true,
            ) {
                if (hashtag == null) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        content = {
                            Text(
                                text = "#hashtag",
                                modifier = Modifier.placeholder(true),
                            )
                        },
                    )
                } else {
                    val subtitle = formatHashtagSubtitle(hashtag)
                    ListItem(
                        leadingContent = {
                            FAIcon(
                                imageVector = FontAwesomeIcons.Solid.Hashtag,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        supportingContent =
                            subtitle?.let {
                                {
                                    Text(
                                        text = it,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        content = {
                            Text(
                                text = hashtag.hashtag,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
        appendStateUI(this)
    }
    pagingError(hashtags)
    hashtags.onLoading {
        val placeholderCount = 10
        items(placeholderCount) { index ->
            AdaptiveCard(
                index = index,
                totalCount = placeholderCount,
                respectTimelineMode = true,
            ) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    content = {
                        Text(
                            text = "#hashtag",
                            modifier = Modifier.placeholder(true),
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun searchBarPresenter(
    initialQuery: String = "",
    accountType: AccountType = AccountType.Guest,
): SearchBarState {
    val suggestionsState =
        remember {
            SearchSuggestionsPresenter(initialAccountType = accountType)
        }.invoke()
    val queryTextState = rememberTextFieldState(initialText = initialQuery)
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank()) {
            suggestionsState.recordKeyword(initialQuery)
        }
    }
    LaunchedEffect(accountType) {
        suggestionsState.updateAccountType(accountType)
    }
    LaunchedEffect(queryTextState) {
        snapshotFlow { queryTextState.text.toString() }
            .distinctUntilChanged()
            .collect(suggestionsState::updateDraftQuery)
    }
    return createSearchBarState(suggestionsState, queryTextState)
}

internal fun createSearchBarState(
    suggestionsState: SearchSuggestionsState,
    queryTextState: TextFieldState,
): SearchBarState =
    object :
        SearchBarState,
        SearchSuggestionsState by suggestionsState {
        override val queryTextState: TextFieldState
            get() = queryTextState

        override fun setQuery(query: String) {
            if (queryTextState.text.toString() == query) return
            queryTextState.edit {
                delete(0, queryTextState.text.length)
                append(query)
            }
        }
    }

internal interface SearchBarState : SearchSuggestionsState {
    val queryTextState: TextFieldState

    fun setQuery(query: String)
}
