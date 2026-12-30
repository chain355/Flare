package dev.dimension.flare.ui.screen.settings

import compose.icons.fontawesomeicons.solid.Rss

import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.screen.home.platformDisplayName

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationConstants
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import dev.dimension.flare.ui.component.CouiPrimaryButton as Button
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import dev.dimension.flare.ui.component.CouiBottomSheet as ModalBottomSheet
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.itos.coui.menu.couiMenuAnchor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Bars
import compose.icons.fontawesomeicons.solid.CircleMinus
import compose.icons.fontawesomeicons.solid.CirclePlus
import compose.icons.fontawesomeicons.solid.Pen
import compose.icons.fontawesomeicons.solid.Plus
import compose.icons.fontawesomeicons.solid.TableList
import compose.icons.fontawesomeicons.solid.Trash
import dev.dimension.flare.R
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.data.model.tab.UiTimelineTabItem
import dev.dimension.flare.ui.common.itemsIndexed
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.LocalCouiCapsuleBlurEnabled
import dev.dimension.flare.ui.component.LocalCouiCapsuleConsumeDragEnabled
import dev.dimension.flare.ui.component.RichText
import dev.dimension.flare.ui.component.TabIcon
import dev.dimension.flare.ui.component.TabRowIndicator
import dev.dimension.flare.ui.component.listCard
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.model.asText
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import dev.dimension.flare.ui.component.Text as UiText
import dev.dimension.flare.ui.component.resolveText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TabAddBottomSheet(
    tabs: ImmutableList<UiTimelineTabItem>,
    allTabs: AllTabsPresenter.State,
    onDismissRequest: () -> Unit,
    onAddTab: (UiTimelineTabItem) -> Unit,
    onDeleteTab: (String) -> Unit,
    toAddRssSource: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
    ) {
        // 第 5 项：ModalBottomSheet 的裁剪层会让胶囊按钮的 floating material 只留材质、内容空白；
        // 同时按钮消费纵向拖拽会让 sheet 手势结算错位。浮层内统一回退实色并交还拖拽。
        CompositionLocalProvider(
            LocalCouiCapsuleBlurEnabled provides false,
            LocalCouiCapsuleConsumeDragEnabled provides true,
        ) {
        @Composable
        fun TabItem(
            tabItem: UiTimelineTabItem,
            modifier: Modifier = Modifier,
        ) {
            ListTabItem(
                data = tabItem,
                isAdded = tabs.any { tab -> tabItem.id == tab.id },
                modifier = modifier,
                onClick = {
                    if (tabs.any { tab -> tabItem.id == tab.id }) {
                        onDeleteTab(tabItem.id)
                    } else {
                        onAddTab(tabItem)
                    }
                },
            )
        }
        Column(
            modifier = Modifier.fillMaxHeight().padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val guestGroups = allTabs.guestPluginTabs
            val accountTabGroups = allTabs.accountTabs.takeSuccess() ?: persistentListOf()
            val pagerState =
                rememberPagerState {
                    1 + guestGroups.size + accountTabGroups.size
                }
            val scope = rememberCoroutineScope()
            // 第 5 项：分类超过 3 个时，分段选择器里塞不下（截图里只剩一排点），
            // 改成「当前分类胶囊 + CouiChoiceMenu」选择；不超过 3 个仍用分段选择器。
            // 第 5 项修正：名称要用富文本的 innerText，直接 toString 会显示 UiRichText(...) 调试串。
            val sectionLabels: List<String> =
                buildList {
                    add(stringResource(R.string.rss_title))
                    guestGroups.forEach { add(it.title.resolveText()) }
                    accountTabGroups.forEach { tab ->
                        add(platformDisplayName(tab.profile.platformId))
                    }
                }
            // 菜单图标：RSS 用图标，账号组用对应平台图标，插件组无图标。
            val sectionIcons: List<androidx.compose.ui.graphics.vector.ImageVector?> =
                buildList {
                    add(compose.icons.FontAwesomeIcons.Solid.Rss)
                    guestGroups.forEach { add(null) }
                    accountTabGroups.forEach { tab ->
                        val platform = tab.profile.platformId
                        add(
                            when (val icon = tab.profile.platformIcon) {
                                is dev.dimension.flare.data.model.IconType.Material -> icon.icon.toImageVector()
                                is dev.dimension.flare.data.model.IconType.Mixed -> icon.icon.toImageVector()
                                else -> dev.dimension.flare.ui.screen.home.pluginPlatformIcon(platform)
                            },
                        )
                    }
                }
            if (sectionLabels.size > 3) {
                var sectionMenuExpanded by remember { mutableStateOf(false) }
                val sectionMenuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                ) {
                    // COUI 17 原生次级胶囊按钮（分组切换），强调色取系统主题色。
                    com.itos.coui.button.Button(
                        onClick = { sectionMenuAnchor.open { sectionMenuExpanded = true } },
                        dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                        style = com.itos.coui.button.CouiButtonStyle.Secondary,
                        themeTint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        modifier = Modifier.couiMenuAnchor(sectionMenuAnchor),
                    ) {
                        sectionIcons.getOrNull(pagerState.currentPage)?.let { icon ->
                            FAIcon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = com.itos.coui.theme.LocalCouiContentColor.current,
                            )
                            // 第 4 项：与首页左上角切换按钮一致，图标与名称间距 8dp。
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = sectionLabels.getOrElse(pagerState.currentPage) { "" },
                            maxLines = 1,
                            color = com.itos.coui.theme.LocalCouiContentColor.current,
                        )
                        // 与首页选项卡胶囊保持一致：文字右侧带 COUI ↕ 箭头。
                        FAIcon(
                            imageVector = dev.dimension.flare.ui.component.CouiSelectArrowIcon,
                            contentDescription = null,
                            tint = com.itos.coui.theme.LocalCouiContentColor.current,
                            modifier = Modifier.size(width = 11.dp, height = 19.dp),
                        )
                    }
                    dev.dimension.flare.ui.component.CouiChoiceMenu(
                        expanded = sectionMenuExpanded,
                        onDismissRequest = { sectionMenuExpanded = false },
                        items = sectionLabels.mapIndexed { index, label -> index to label },
                        selectedKey = pagerState.currentPage,
                        onSelect = { index ->
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        anchor = sectionMenuAnchor,
                        iconProvider = { index -> sectionIcons.getOrNull(index) },
                    )
                }
            } else {
                dev.dimension.flare.ui.component.CouiTabRow(
                    selectedIndex = pagerState.currentPage,
                    labels = sectionLabels,
                    onSelected = { index ->
                        scope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    },
                )
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxHeight(),
                verticalAlignment = Alignment.Top,
            ) { page ->
                when {
                    page == 0 -> {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (allTabs.rssTabs.isNotEmpty()) {
                                item(key = "rss-tabs") {
                                    CouiSettingsGroup {
                                        allTabs.rssTabs.forEachIndexed { index, tab ->
                                            if (index > 0) CouiSettingsDivider()
                                            TabItem(tab)
                                        }
                                    }
                                }
                            }
                            item {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    // 第 7 项：旧 Material 按钮换成 COUI 17 原生一级胶囊按钮。
                                    com.itos.coui.button.Button(
                                        onClick = toAddRssSource,
                                        dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                                        style = com.itos.coui.button.CouiButtonStyle.Primary,
                                        colors =
                                            com.itos.coui.button.CouiButtonDefaults.primaryColors(
                                                androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                            ),
                                        themeTint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                    ) {
                                        FAIcon(
                                            imageVector = FontAwesomeIcons.Solid.Plus,
                                            contentDescription = stringResource(R.string.add_rss_source),
                                            tint = com.itos.coui.theme.LocalCouiContentColor.current,
                                        )
                                        androidx.compose.foundation.layout.Spacer(
                                            androidx.compose.ui.Modifier.width(6.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.add_rss_source),
                                            color = com.itos.coui.theme.LocalCouiContentColor.current,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    page in 1..guestGroups.size -> {
                        val group = guestGroups[page - 1]
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (group.tabs.isNotEmpty()) {
                                item(key = "guest-tabs") {
                                    CouiSettingsGroup {
                                        group.tabs.forEachIndexed { index, item ->
                                            if (index > 0) CouiSettingsDivider()
                                            TabItem(item)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val accountTabs = accountTabGroups.getOrNull(page - 1 - guestGroups.size)
                        if (accountTabs != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                var selectedIndex by remember { mutableIntStateOf(0) }
                                if (accountTabs.tabs.size > 1) {
                                    // 第 5 项：账号内的分类切换（如微博「关注 / 推荐」）改用 COUI ChipTab，
                                    // 与通知页、评论区筛选栏同款凝光胶囊，不再用 Material FilterChip。
                                    dev.dimension.flare.ui.component.CouiChipTabRow(
                                        items =
                                            accountTabs.tabs.mapIndexed { index, section ->
                                                index to section.title.resolveText()
                                            },
                                        selectedKey = selectedIndex,
                                        onSelectedKeyChange = { selectedIndex = it as Int },
                                        // 第 2 项：采样源底色取面板容器色，避免 ChipTab 背后出现色差横带。
                                        backgroundColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow,
                                    )
                                }
                                if (accountTabs.tabsLoaded && accountTabs.tabs.isEmpty()) {
                                    ListEmptyView(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                        text = stringResource(R.string.empty_tab_candidates),
                                        icon = FontAwesomeIcons.Solid.TableList,
                                    )
                                }
                                when (selectedIndex) {
                                    in accountTabs.tabs.indices -> {
                                        val section = accountTabs.tabs[selectedIndex]
                                        LazyColumn(
                                            contentPadding = PaddingValues(vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(0.dp),
                                        ) {
                                            itemsIndexed(
                                                state = section.data,
                                                key = { it.id },
                                                loadingCount = 1,
                                                loadingContent = { _, _ ->
                                                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                                        CircularProgressIndicator()
                                                    }
                                                },
                                                errorContent = {
                                                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            stringResource(R.string.plugin_marketplace_failed),
                                                            color = MaterialTheme.colorScheme.error,
                                                        )
                                                        TextButton(onClick = { (section.data as? PagingState.Error)?.onRetry?.invoke() }) {
                                                            Text(stringResource(R.string.plugin_retry))
                                                        }
                                                    }
                                                },
                                                emptyContent = {
                                                    ListEmptyView(
                                                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                                        text = stringResource(R.string.empty_tab_candidates),
                                                        icon = FontAwesomeIcons.Solid.TableList,
                                                    )
                                                },
                                            ) { index, count, item ->
                                                Column(
                                                    modifier =
                                                        Modifier
                                                            .animateItem()
                                                            .clip(tabCardShape(index, count))
                                                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                                ) {
                                                    if (index > 0) CouiSettingsDivider()
                                                    TabItem(item)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

internal fun tabCardShape(
    index: Int,
    count: Int,
    radius: Dp = 20.dp,
): Shape {
    val top = if (index <= 0) radius else 0.dp
    val bottom = if (index >= count - 1) radius else 0.dp
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

@Composable
internal fun ListTabItem(
    data: UiTimelineTabItem,
    isAdded: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    CouiSettingsRawItem(
        modifier = modifier,
        title = { UiText(data.title) },
        icon = { TabIcon(data) },
        onClick = onClick,
        trailing = {
            if (isAdded) {
                FAIcon(
                    FontAwesomeIcons.Solid.CircleMinus,
                    contentDescription = stringResource(id = R.string.tab_settings_remove),
                )
            } else {
                FAIcon(
                    FontAwesomeIcons.Solid.CirclePlus,
                    contentDescription = stringResource(id = R.string.tab_settings_add),
                )
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LazyItemScope.TabCustomItem(
    item: UiTimelineTabItem,
    isEditing: Boolean,
    deleteTab: (UiTimelineTabItem) -> Unit,
    editTab: (UiTimelineTabItem) -> Unit,
    reorderableLazyColumnState: ReorderableLazyListState,
    canSwipeToDelete: Boolean,
    modifier: Modifier = Modifier,
    cardShape: Shape = RoundedCornerShape(20.dp),
    showDivider: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val swipeState =
        rememberSwipeToDismissBoxState()
    LaunchedEffect(swipeState.settledValue) {
        if (swipeState.settledValue != SwipeToDismissBoxValue.Settled) {
            delay(AnimationConstants.DefaultDurationMillis.toLong())
            swipeState.reset()
            deleteTab(item)
        }
    }
    ReorderableItem(reorderableLazyColumnState, key = item.id, modifier = modifier) { isDragging ->
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            if (showDivider) {
                CouiSettingsDivider()
            }
            AnimatedVisibility(
                visible = swipeState.settledValue == SwipeToDismissBoxValue.Settled,
                exit =
                    shrinkVertically(
                        animationSpec = tween(),
                        shrinkTowards = Alignment.Top,
                    ) + fadeOut(),
            ) {
                val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp)
                val isSwiping =
                    swipeState.dismissDirection != SwipeToDismissBoxValue.Settled
                SwipeToDismissBox(
                    state = swipeState,
                    enableDismissFromEndToStart = canSwipeToDelete,
                    enableDismissFromStartToEnd = canSwipeToDelete,
                    backgroundContent = {
                        val alignment =
                            when (swipeState.dismissDirection) {
                                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                                SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                                SwipeToDismissBoxValue.Settled -> Alignment.Center
                            }
                        if (swipeState.dismissDirection != SwipeToDismissBoxValue.Settled) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.error, shape = cardShape)
                                        .padding(16.dp),
                            ) {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.Trash,
                                    contentDescription = stringResource(id = R.string.tab_settings_remove),
                                    modifier =
                                        Modifier
                                            .align(alignment),
                                    tint = MaterialTheme.colorScheme.onError,
                                )
                            }
                        }
                    },
                ) {
                    CouiSettingsRawItem(
                        title = { UiText(item.title) },
                        icon = { TabIcon(item) },
                        modifier =
                            Modifier
                                .graphicsLayer { translationY = elevation.toPx() }
                                .background(
                                    if (isDragging || isSwiping || isEditing) {
                                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f)
                                    } else {
                                        Color.Transparent
                                    },
                                ),
                        trailing = {
                            Row {
                                IconButton(
                                    onClick = {
                                        editTab.invoke(item)
                                    },
                                ) {
                                    FAIcon(
                                        FontAwesomeIcons.Solid.Pen,
                                        contentDescription = stringResource(id = R.string.tab_settings_edit),
                                    )
                                }
                                IconButton(
                                    modifier =
                                        Modifier.draggableHandle(
                                            onDragStarted = {
                                                haptics.performHapticFeedback(
                                                    HapticFeedbackType.Confirm,
                                                )
                                            },
                                            onDragStopped = {
                                                haptics.performHapticFeedback(
                                                    HapticFeedbackType.Confirm,
                                                )
                                            },
                                        ),
                                    onClick = {},
                                ) {
                                    FAIcon(
                                        FontAwesomeIcons.Solid.Bars,
                                        contentDescription = stringResource(id = R.string.tab_settings_drag),
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
