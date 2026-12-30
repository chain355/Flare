package dev.dimension.flare.ui.screen.settings

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.SegmentedListItem
import com.itos.coui.switch.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.Pen
import compose.icons.fontawesomeicons.solid.Plus
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.LocalFilterPresenter
import dev.dimension.flare.ui.presenter.settings.LocalFilterState
import dev.dimension.flare.ui.presenter.settings.MxgaSettingsPresenter
import dev.dimension.flare.ui.presenter.settings.MxgaSettingsState
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import dev.dimension.flare.ui.theme.segmentedShapes2
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LocalFilterScreen(
    onBack: () -> Unit,
    edit: (String) -> Unit,
    add: () -> Unit,
) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val state by producePresenter {
        presenter()
    }

    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.settings_local_filter_title))
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
                actions = {
                    IconButton(onClick = add) {
                        FAIcon(
                            FontAwesomeIcons.Solid.Plus,
                            contentDescription = stringResource(id = R.string.local_filter_add),
                        )
                    }
                },
                scrollBehavior = topAppBarScrollBehavior,
            )
        },
        modifier =
            Modifier
                .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
    ) { contentPadding ->
        val lazyListState = rememberLazyListState()
        // 每次进入本地过滤器页都从顶部开始显示，避免恢复上次滚动位置。
        LaunchedEffect(Unit) {
            lazyListState.scrollToItem(0)
        }
        LaunchedEffect(state.mxgaState.hasXQtAccount, state.items) {
            lazyListState.scrollToItem(0)
        }
        LazyColumn(
            state = lazyListState,
            contentPadding = contentPadding,
            modifier =
                Modifier
                    // 列表最后一项与屏幕底缘留 16dp。
                    .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (state.mxgaState.hasXQtAccount) {
                item {
                    MxgaSettingsSection(state.mxgaState)
                }
            }
            state.items.onSuccess { list ->
                if (list.isEmpty() && !state.mxgaState.hasXQtAccount) {
                    item {
                        ListEmptyView(
                            modifier = Modifier.fillParentMaxSize(),
                        )
                    }
                } else {
                    item(key = "local_filter_list_group") {
                        CouiSettingsGroup {
                            list.forEachIndexed { index, item ->
                                if (index > 0) CouiSettingsDivider()
                                CouiSettingsRawItem(
                                    title = { Text(text = item.keyword) },
                                    summary =
                                        item.isRegex.takeIf { it }?.let {
                                            {
                                                Text(text = stringResource(id = R.string.local_filter_regex))
                                            }
                                        },
                                    onClick = { edit(item.keyword) },
                                    trailing = {
                                        IconButton(onClick = {
                                            edit(item.keyword)
                                        }) {
                                            FAIcon(
                                                FontAwesomeIcons.Solid.Pen,
                                                contentDescription = stringResource(id = R.string.local_filter_edit_title),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MxgaSettingsSection(state: MxgaSettingsState) {
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        CouiSettingsGroup {
            CouiSettingsSwitchItem(
                title = stringResource(id = R.string.settings_mxga_filter_title),
                summary = stringResource(id = R.string.settings_mxga_filter_description),
                checked = state.isEnabled,
                onCheckedChange = state::setEnabled,
            )
            CouiSettingsDivider()
            CouiSettingsRawItem(
                title = { Text(text = stringResource(id = R.string.settings_mxga_refresh_title)) },
                summary = {
                    Text(text = mxgaStatusText(state))
                },
                onClick = state::refresh,
                trailing = {
                    if (state.isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                        )
                    }
                },
            )
        }
        TextButton(
            onClick = {
                uriHandler.openUri("https://github.com/foru17/make-x-great-again")
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(text = stringResource(id = R.string.settings_mxga_learn_more))
        }
    }
}

@Composable
private fun presenter() =
    run {
        val localFilterState = remember { LocalFilterPresenter() }.invoke()
        val mxgaState = remember { MxgaSettingsPresenter() }.invoke()
        object : LocalFilterState by localFilterState {
            val mxgaState = mxgaState
        }
    }

@Composable
private fun mxgaStatusText(state: MxgaSettingsState): String =
    when {
        state.isRefreshing -> {
            stringResource(id = R.string.settings_mxga_refreshing)
        }

        state.lastCheckedAt <= 0L -> {
            stringResource(id = R.string.settings_mxga_never_refreshed)
        }

        else -> {
            val lastChecked =
                DateUtils
                    .getRelativeTimeSpanString(
                        state.lastCheckedAt,
                        System.currentTimeMillis(),
                        DateUtils.MINUTE_IN_MILLIS,
                    ).toString()
            stringResource(
                id = R.string.settings_mxga_last_refreshed,
                lastChecked,
            )
        }
    }
