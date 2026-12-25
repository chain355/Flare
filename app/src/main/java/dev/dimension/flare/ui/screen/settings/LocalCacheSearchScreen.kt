package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Robot
import compose.icons.fontawesomeicons.solid.Users
import dev.dimension.flare.R
import dev.dimension.flare.feature.agent.localhistory.LocalHistoryAgentTarget
import dev.dimension.flare.ui.common.itemsIndexed
import dev.dimension.flare.ui.component.CouiChipTabRow
import dev.dimension.flare.ui.component.CouiSearchTopBar
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.status.AdaptiveCard
import dev.dimension.flare.ui.component.status.LazyStatusVerticalStaggeredGrid
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.component.status.status
import dev.dimension.flare.ui.model.ClickContext
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.LocalCacheSearchPresenter
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.toImmutableList
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun LocalCacheSearchScreen(
    onBack: () -> Unit,
    onAskAiClick: (String?, LocalHistoryAgentTarget) -> Unit = { _, _ -> },
) {
    val state by producePresenter {
        presenter()
    }
    val textFieldState = rememberTextFieldState()
    val uriHandler = LocalUriHandler.current
    val lazyListState = rememberLazyStaggeredGridState()
    val showAskAi = LocalTimelineAppearance.current.aiConfig.agent
    // COUI 搜索栏的展开状态：展开后库自动提供「取消」胶囊收回。
    var expanded by remember { mutableStateOf(false) }
    val query = textFieldState.text.toString()
    FlareScaffold(
        topBar = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth(),
            ) {
                CouiSearchTopBar(
                    query = query,
                    onQueryChange = { new ->
                        textFieldState.edit {
                            delete(0, length)
                            append(new)
                        }
                    },
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    onSearch = {
                        state.setQuery(textFieldState.text.toString())
                    },
                    onBack = onBack,
                    placeholder = stringResource(R.string.local_history_search_placeholder),
                    // 第 8 项：本地浏览记录页搜索栏屏幕边距 16dp。
                    horizontalPadding = 0.dp,
                )
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier.fillMaxSize().imePadding(),
        ) {
            LazyStatusVerticalStaggeredGrid(
                state = lazyListState,
                contentPadding = contentPadding,
                modifier = Modifier.fillMaxSize(),
            ) {
                item(
                    span = StaggeredGridItemSpan.FullLine,
                ) {
                    // 分类胶囊（COUI ChipTab）：动态 / 用户。
                    val items =
                        state.allSearchTypes.associate { searchType ->
                            searchType to stringResource(id = searchType.title)
                        }
                    CouiChipTabRow(
                        items = items.map { (key, label) -> key to label },
                        selectedKey = state.selectedSearchType,
                        onSelectedKeyChange = { state.setSearchType(it as SearchType) },
                        modifier =
                            Modifier
                                .padding(horizontal = 0.dp, vertical = 0.dp)
                                .widthIn(max = 300.dp),
                    )
                }
                when (state.selectedSearchType) {
                    SearchType.Status -> {
                        status(
                            if (textFieldState.text.isEmpty()) {
                                state.history
                            } else {
                                state.data
                            },
                        )
                    }

                    SearchType.User -> {
                        itemsIndexed(
                            if (textFieldState.text.isEmpty()) {
                                state.userHistory
                            } else {
                                state.searchUser
                            },
                            emptyContent = {
                                ListEmptyView(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                    text = stringResource(R.string.empty_user_history),
                                    icon = FontAwesomeIcons.Solid.Users,
                                )
                            },
                        ) { index, itemsCount, user ->
                            AdaptiveCard(
                                index = index,
                                totalCount = itemsCount,
                                content = {
                                    AccountItem(
                                        userState = UiState.Success(user),
                                        onClick = { user.onClicked.invoke(ClickContext(uriHandler::openUri)) },
                                        toLogin = {},
                                    )
                                },
                            )
                        }
                    }
                }
            }
            if (showAskAi && query.isNotBlank() && expanded) {
                ExtendedFloatingActionButton(
                    onClick = {
                        onAskAiClick(
                            query.trim().takeIf { it.isNotEmpty() },
                            state.selectedSearchType.toLocalHistoryAgentTarget(),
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
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun presenter() =
    run {
        val state = remember { LocalCacheSearchPresenter() }.invoke()
        var selectedSearchType by remember { mutableStateOf(SearchType.Status) }
        object : LocalCacheSearchPresenter.State by state {
            val selectedSearchType = selectedSearchType
            val allSearchTypes = SearchType.entries.toImmutableList()

            fun setSearchType(value: SearchType) {
                selectedSearchType = value
            }
        }
    }

private enum class SearchType(
    val title: Int,
) {
    Status(R.string.local_history_search_status_title),
    User(R.string.local_history_search_user_title),
}

private fun SearchType.toLocalHistoryAgentTarget(): LocalHistoryAgentTarget =
    when (this) {
        SearchType.Status -> LocalHistoryAgentTarget.Posts
        SearchType.User -> LocalHistoryAgentTarget.Users
    }
