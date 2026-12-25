package dev.dimension.flare.ui.screen.misskey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.EllipsisVertical
import compose.icons.fontawesomeicons.solid.HeartCircleMinus
import compose.icons.fontawesomeicons.solid.HeartCirclePlus
import compose.icons.fontawesomeicons.solid.Minus
import compose.icons.fontawesomeicons.solid.Plus
import dev.dimension.flare.R
import dev.dimension.flare.common.isRefreshing
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.common.plus
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.TabRowIndicator
import dev.dimension.flare.ui.component.uiListItemComponent
import dev.dimension.flare.ui.model.UiList
import dev.dimension.flare.ui.presenter.home.misskey.MisskeyChannelListPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelListScreen(
    accountType: AccountType,
    toTimeline: (UiList) -> Unit,
    onBack: () -> Unit,
) {
    val state by producePresenter {
        remember {
            MisskeyChannelListPresenter(accountType)
        }.invoke()
    }
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    FlareScaffold(
        modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.home_tab_channels_title))
                },
                subtitle = {
                    // COUI 分段选择器：频道分类。
                    dev.dimension.flare.ui.component.CouiTabRow(
                        selectedIndex = state.allTypes.indexOf(state.type).coerceAtLeast(0),
                        labels =
                            state.allTypes.map { type ->
                                stringResource(
                                    when (type) {
                                        MisskeyChannelListPresenter.State.Type.Following -> {
                                            R.string.misskey_channel_tab_following
                                        }

                                        MisskeyChannelListPresenter.State.Type.Favorites -> {
                                            R.string.misskey_channel_tab_favorites
                                        }

                                        MisskeyChannelListPresenter.State.Type.Owned -> {
                                            R.string.misskey_channel_tab_owned
                                        }

                                        MisskeyChannelListPresenter.State.Type.Featured -> {
                                            R.string.misskey_channel_tab_featured
                                        }
                                    },
                                )
                            },
                        onSelected = { index ->
                            state.allTypes.getOrNull(index)?.let { state.setType(it) }
                        },
                    )
                },
                scrollBehavior = topAppBarScrollBehavior,
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
            )
        },
    ) { contentPadding ->
        RefreshContainer(
            isRefreshing = state.data.isRefreshing,
            onRefresh = { state.refresh() },
            indicatorPadding = contentPadding,
            content = {
                LazyColumn(
                    contentPadding =
                        contentPadding +
                            PaddingValues(
                                vertical = 16.dp,
                                horizontal = screenHorizontalPadding,
                            ),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                ) {
                    uiListItemComponent(
                        items = state.data,
                        onClicked = toTimeline,
                        trailingContent = { item ->
                            var showMenu by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = {
                                    showMenu = true
                                },
                            ) {
                                FAIcon(
                                    FontAwesomeIcons.Solid.EllipsisVertical,
                                    contentDescription = stringResource(R.string.more),
                                )
                            }
                            val unfollowLabel = stringResource(R.string.channel_item_unfollow)
                                val followLabel = stringResource(R.string.channel_item_follow)
                                val unfavouriteLabel = stringResource(R.string.channel_item_unfavourite)
                                val favouriteLabel = stringResource(R.string.channel_item_favourite)
                                val menuItems =
                                    buildList {
                                        if (item.isFollowing == true) {
                                            add(
                                                dev.dimension.flare.ui.component.CouiDropdownItem<() -> Unit>(
                                                    value = { state.unfollow(item) },
                                                    label = unfollowLabel,
                                                    icon = FontAwesomeIcons.Solid.Minus,
                                                ),
                                            )
                                        } else {
                                            add(
                                                dev.dimension.flare.ui.component.CouiDropdownItem<() -> Unit>(
                                                    value = { state.follow(item) },
                                                    label = followLabel,
                                                    icon = FontAwesomeIcons.Solid.Plus,
                                                ),
                                            )
                                        }
                                        if (item.isFavorited == true) {
                                            add(
                                                dev.dimension.flare.ui.component.CouiDropdownItem<() -> Unit>(
                                                    value = { state.unfavorite(item) },
                                                    label = unfavouriteLabel,
                                                    icon = FontAwesomeIcons.Solid.HeartCircleMinus,
                                                ),
                                            )
                                        } else {
                                            add(
                                                dev.dimension.flare.ui.component.CouiDropdownItem<() -> Unit>(
                                                    value = { state.favorite(item) },
                                                    label = favouriteLabel,
                                                    icon = FontAwesomeIcons.Solid.HeartCirclePlus,
                                                ),
                                            )
                                        }
                                    }
                                dev.dimension.flare.ui.component.CouiDropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = {
                                        showMenu = false
                                    },
                                    items = menuItems,
                                    onItemClick = { action -> action() },
                                )
                        },
                    )
                }
            },
        )
    }
}
