package dev.dimension.flare.ui.screen.home

import dev.dimension.flare.ui.component.TabRowIndicator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.common.isRefreshing
import dev.dimension.flare.data.datasource.microblog.NotificationFilter
import dev.dimension.flare.data.model.BottomBarBehavior
import dev.dimension.flare.data.model.TimelineDisplayMode
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.FlareTopAppBar
import dev.dimension.flare.ui.component.LocalGlobalAppearance
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.platform.isCompatScreen
import dev.dimension.flare.ui.component.status.LazyStatusVerticalStaggeredGrid
import dev.dimension.flare.ui.component.status.status
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.home.AllNotificationPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.isLightTheme
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(
    ExperimentalMaterial3Api::class,
)
@Composable
internal fun NotificationScreen() {
    val state by producePresenter(key = "notification") {
        presenter()
    }
    val lazyListState = rememberLazyStaggeredGridState()
    RegisterTabCallback(
        lazyListState = lazyListState,
        onRefresh = {
            state.refresh()
        },
    )
    val isCompatScreen = isCompatScreen()
    val topAppBarScrollBehavior =
        if (LocalGlobalAppearance.current.bottomBarBehavior == BottomBarBehavior.AlwaysShow) {
            TopAppBarDefaults.pinnedScrollBehavior()
        } else {
            TopAppBarDefaults.enterAlwaysScrollBehavior()
        }
    FlareScaffold(
        topBar = {
            FlareTopAppBar(
                colors =
                    when (LocalTimelineAppearance.current.timelineDisplayMode) {
                        TimelineDisplayMode.Plain if isLightTheme() && isCompatScreen() -> {
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                scrolledContainerColor = MaterialTheme.colorScheme.surface,
                                actionIconContentColor = MaterialTheme.colorScheme.primary,
                            )
                        }

                        else -> {
                            TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                scrolledContainerColor = MaterialTheme.colorScheme.background,
                                actionIconContentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                title = {
                    if (state.canSwitchAccount) {
                        // COUI 分段选择器：账号切换（文字标签）。
                        dev.dimension.flare.ui.component.CouiTabRow(
                            selectedIndex = state.selectedAccountIndex.coerceAtLeast(0),
                            labels =
                                state.notifications.map { item ->
                                    platformDisplayName(item.profile.platformId)
                                },
                            onSelected = { index ->
                                state.notifications.getOrNull(index)?.profile?.let { account ->
                                    state.setAccount(account)
                                }
                            },
                        )
                    } else {
                        Text(text = stringResource(id = R.string.home_tab_notifications_title))
                    }
                },
                scrollBehavior = topAppBarScrollBehavior,
                actions = {
                    if (!isCompatScreen) {
                        state.supportedNotificationFilters.onSuccess { filters ->
                            if (filters.size > 1) {
                                NotificationFilterSelector(
                                    filters,
                                    state.selectedFilter,
                                    onFilterChanged = {
                                        state.setFilter(it)
                                    },
                                    modifier =
                                        Modifier
                                            .padding(horizontal = screenHorizontalPadding),
                                )
                            }
                        }
                    }
                },
            )
        },
        modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
    ) { contentPadding ->
        RefreshContainer(
            indicatorPadding = contentPadding,
            onRefresh = state::refresh,
            isRefreshing = state.timeline.isRefreshing,
            content = {
                LazyStatusVerticalStaggeredGrid(
                    state = lazyListState,
                    contentPadding = contentPadding,
                ) {
                    if (isCompatScreen) {
                        state.supportedNotificationFilters.onSuccess {
                            if (it.size > 1) {
                                item(
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    Box(
                                        modifier =
                                            // 第 12 项：chip tab 容器左右内边距归零，与卡片左边缘齐平。
                                            Modifier
                                                .fillMaxWidth(),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        NotificationFilterSelector(
                                            it,
                                            state.selectedFilter,
                                            onFilterChanged = {
                                                state.setFilter(it)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    status(state.timeline)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NotificationFilterSelector(
    filters: ImmutableList<NotificationFilter>,
    selectedFilter: NotificationFilter?,
    onFilterChanged: (NotificationFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    // COUI ChipTab（胶囊分类）：全部/提及/评论/喜欢 切换。
    dev.dimension.flare.ui.component.CouiChipTabRow(
        modifier = modifier,
        items =
            filters.map { filter ->
                filter as Any to stringResource(id = filter.title)
            },
        selectedKey = selectedFilter,
        onSelectedKeyChange = { key ->
            (key as? NotificationFilter)?.let(onFilterChanged)
        },
    )
}

private val NotificationFilter.title: Int
    get() =
        when (this) {
            NotificationFilter.All -> R.string.notification_tab_all_title
            NotificationFilter.Mention -> R.string.notification_tab_mentions_title
            NotificationFilter.Comment -> R.string.notification_tab_comments_title
            NotificationFilter.Like -> R.string.notification_tab_likes_title
        }

@Composable
private fun presenter() =
    run {
        val scope = rememberCoroutineScope()
        val state =
            remember {
                AllNotificationPresenter()
            }.invoke()
        object : AllNotificationPresenter.State by state {
            fun refresh() {
                scope.launch {
                    state.refreshSuspend()
                }
            }
        }
    }
