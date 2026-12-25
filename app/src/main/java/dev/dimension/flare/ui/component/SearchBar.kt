package dev.dimension.flare.ui.component

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import android.os.Build
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.itos.coui.backdrop.drawCouiBackdrop
import com.itos.coui.shape.CouiCapsuleShape
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.ClockRotateLeft
import compose.icons.fontawesomeicons.solid.MagnifyingGlass
import compose.icons.fontawesomeicons.solid.Xmark
import dev.dimension.flare.R
import dev.dimension.flare.common.ImmutableListWrapper
import dev.dimension.flare.common.isEmpty
import dev.dimension.flare.common.onLoading
import dev.dimension.flare.common.onSuccess
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.ui.component.status.AdaptiveCard
import dev.dimension.flare.ui.component.status.CommonStatusHeaderComponent
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.component.status.UserPlaceholder
import dev.dimension.flare.ui.component.status.pagingError
import dev.dimension.flare.ui.component.status.status
import dev.dimension.flare.ui.model.UiSearchHistory
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.home.SearchHistoryPresenter
import dev.dimension.flare.ui.presenter.home.SearchHistoryState
import dev.dimension.flare.ui.presenter.home.SearchState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material3.SearchBarState as MaterialSearchBarState

@Composable
internal fun SearchBar(
    state: SearchBarState,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    historyFloatingActionButton: @Composable (() -> Unit)? = null,
    /** 搜索区左右内边距：发现页要求 0dp（贴屏幕边），其余页面保持 16dp。 */
    horizontalPadding: androidx.compose.ui.unit.Dp = screenHorizontalPadding,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    SearchContent(
        onSearch = {
            onSearch.invoke(it)
            state.setQuery(it)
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

internal fun LazyStaggeredGridScope.searchContent(state: SearchState) {
    if (state.isSearchUnavailable || state.hasNoResults) {
        item(span = StaggeredGridItemSpan.FullLine) {
            ListEmptyView(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                text = stringResource(if (state.isSearchUnavailable) R.string.search_unavailable else R.string.empty_search_results),
                icon = FontAwesomeIcons.Solid.MagnifyingGlass,
            )
        }
    }
    state.users
        .onSuccess {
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
                        Text(text = stringResource(R.string.search_users))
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
                                if (LocalTimelineAppearance.current.timelineDisplayMode == TimelineDisplayMode.Plain) {
                                    it.padding(horizontal = screenHorizontalPadding)
                                } else {
                                    it
                                }
                            },
                ) {
                    items(itemCount) {
                        val item = get(it)
                        AdaptiveCard(
                            modifier =
                                Modifier
                                    .width(256.dp),
                        ) {
                            if (item == null) {
                                UserPlaceholder(
                                    modifier = Modifier.padding(8.dp),
                                )
                            } else {
                                CommonStatusHeaderComponent(
                                    modifier = Modifier.padding(8.dp),
                                    data = item,
                                )
                            }
                        }
                    }
                }
            }
        }.onLoading {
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
                        Text(text = stringResource(R.string.search_users))
                    },
                )
            }
            items(10) {
                AdaptiveCard(
                    modifier =
                        Modifier
                            .width(256.dp),
                ) {
                    UserPlaceholder(
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }

    pagingError(state.users)
    state.status.onSuccess {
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
                    Text(text = stringResource(R.string.search_status))
                },
            )
        }
    }
    if (!state.status.isEmpty) {
        status(state.status)
    }
}

@Composable
internal fun searchBarPresenter(initialQuery: String = ""): SearchBarState =
    run {
        val searchHistoryState = remember { SearchHistoryPresenter() }.invoke()
        LaunchedEffect(Unit) {
            if (initialQuery.isNotEmpty()) {
                searchHistoryState.addSearchHistory(initialQuery)
            }
        }
        val queryTextState = rememberTextFieldState(initialText = initialQuery)

        object :
            SearchBarState,
            SearchHistoryState by searchHistoryState {
            override val queryTextState: TextFieldState
                get() = queryTextState

            override fun deleteSearchHistory(history: UiSearchHistory) {
                searchHistoryState.deleteSearchHistory(history.keyword)
            }

            override fun setQuery(query: String) {
                if (queryTextState.text == query) return
                queryTextState.edit {
                    delete(0, queryTextState.text.length)
                    append(query)
                }
            }
        }
    }

internal interface SearchBarState : SearchHistoryState {
    val queryTextState: TextFieldState

    fun deleteSearchHistory(history: UiSearchHistory)

    fun setQuery(query: String)
}
