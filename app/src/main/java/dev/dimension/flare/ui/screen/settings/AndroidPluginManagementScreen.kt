package dev.dimension.flare.ui.screen.settings

import androidx.compose.material3.AlertDialog

import android.content.res.Configuration
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import dev.dimension.flare.ui.component.CouiPrimaryButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import dev.dimension.flare.ui.component.FlareCheckbox as Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.dimension.flare.ui.component.CouiFilledTonalButton as FilledTonalButton
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import dev.dimension.flare.ui.component.CouiOutlinedButton as OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import com.itos.coui.switch.Switch
import androidx.compose.material3.Text
import dev.dimension.flare.ui.component.CouiPrimaryButton as TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.core.content.FileProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.CircleInfo
import compose.icons.fontawesomeicons.solid.Download
import compose.icons.fontawesomeicons.solid.ShareNodes
import compose.icons.fontawesomeicons.solid.EllipsisVertical
import compose.icons.fontawesomeicons.solid.Gear
import compose.icons.fontawesomeicons.solid.Globe
import compose.icons.fontawesomeicons.solid.MagnifyingGlass
import compose.icons.fontawesomeicons.solid.Plus
import compose.icons.fontawesomeicons.solid.PuzzlePiece
import compose.icons.fontawesomeicons.solid.Store
import compose.icons.fontawesomeicons.solid.Trash
import compose.icons.fontawesomeicons.solid.Xmark
import dev.dimension.flare.R
import dev.dimension.flare.common.Locale
import dev.dimension.flare.common.PagingState
import dev.dimension.flare.common.isSuccess
import dev.dimension.flare.data.model.PluginPermission
import dev.dimension.flare.data.repository.PluginAuthoringPhase
import dev.dimension.flare.di.koinGet
import dev.dimension.flare.feature.plugin.PluginSubsystemV1
import dev.dimension.flare.feature.plugin.abi.PluginAbiV1
import dev.dimension.flare.feature.plugin.installer.PluginInstallWarningTypeV1
import dev.dimension.flare.feature.plugin.installer.PluginInstallWarningV1
import dev.dimension.flare.feature.plugin.management.PluginInstallReviewV1
import dev.dimension.flare.feature.plugin.management.PluginManagementItemV1
import dev.dimension.flare.feature.plugin.management.PluginManagementPresenterV1
import dev.dimension.flare.feature.plugin.management.PluginManagementStateV1
import dev.dimension.flare.feature.plugin.management.PluginMarketplacePresenter
import dev.dimension.flare.feature.plugin.marketplace.PluginMarketplaceEntryV1
import dev.dimension.flare.ui.common.itemsIndexed
import dev.dimension.flare.ui.component.BackArrow
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.RefreshContainer
import dev.dimension.flare.ui.component.resolveText
import dev.dimension.flare.ui.component.status.ListEmptyView
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import dev.dimension.flare.ui.theme.segmentedShapes2
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import moe.tlaster.precompose.molecule.producePresenter
import okio.buffer
import okio.source
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AndroidPluginManagementScreen(
    onBack: () -> Unit,
    onSettings: (String) -> Unit,
    onCreateWithAI: () -> Unit = {},
    onExtensions: (String) -> Unit = {},
    onOpenMarketplace: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subsystem = koinGet<PluginSubsystemV1>()
    val presenter =
        remember(subsystem) {
            PluginManagementPresenterV1(
                subsystem,
                dev.dimension.flare.di
                    .koinGet<kotlinx.coroutines.CoroutineScope>(),
            )
        }
    DisposableEffect(presenter) {
        onDispose { presenter.close() }
    }
    val state by presenter.state.collectAsState()
    var checkingUpdates by remember { mutableStateOf(false) }

    fun checkUpdates(forceRefresh: Boolean = true) {
        if (state.busy || checkingUpdates) return
        checkingUpdates = true
        scope.launchPresenterAction {
            try {
                presenter.checkUpdates(forceRefresh)
            } finally {
                checkingUpdates = false
            }
        }
    }
    LaunchedEffect(presenter) {
        checkUpdates(forceRefresh = false)
    }
    LaunchedEffect(presenter) {
        PluginFileImport.pending.collect { uri ->
            if (uri != null) {
                scope.launchPresenterAction {
                    try {
                        val source =
                            context.contentResolver
                                .openInputStream(uri)
                                ?.source()
                                ?.buffer()
                        if (source == null) {
                            presenter.reportOperationFailure()
                        } else {
                            source.use { presenter.inspect(it) }
                        }
                    } finally {
                        PluginFileImport.consume(uri)
                    }
                }
            }
        }
    }
    var pendingUninstallId by remember { mutableStateOf<String?>(null) }
    val pendingUninstall = state.plugins.firstOrNull { it.pluginId == pendingUninstallId }
    val pendingAuthored = state.authoredPlugins.firstOrNull { it.id == pendingUninstallId }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri ?: return@rememberLauncherForActivityResult
            scope.launchPresenterAction {
                val source =
                    context.contentResolver
                        .openInputStream(uri)
                        ?.source()
                        ?.buffer()
                if (source == null) {
                    presenter.reportOperationFailure()
                } else {
                    source.use { presenter.inspect(it) }
                }
            }
        }

    if (state.gitHubInstall != null) {
        GitHubInstallDialog(
            state = state,
            onInstall = { url -> scope.launchPresenterAction { presenter.inspectGitHub(url) } },
            onConfirm = { addDefaultTabs -> scope.launchPresenterAction { presenter.confirmInstall(addDefaultTabs) } },
            onConfirmDownload = { scope.launchPresenterAction { presenter.confirmRepositoryDownload() } },
            onCancelDownload = { scope.launchPresenterAction { presenter.cancelRepositoryDownload() } },
            onUrlChanged = presenter::clearGitHubInstallError,
            onDismiss = { scope.launchPresenterAction { presenter.cancelInstall() } },
        )
    }

    if (state.needsRepositoryDownloadConfirmation && state.gitHubInstall == null) {
        dev.dimension.flare.ui.component.CouiConfirmDialog(
            onDismissRequest = { scope.launchPresenterAction { presenter.cancelRepositoryDownload() } },
            title = stringResource(R.string.plugin_large_repository_title),
            message = stringResource(R.string.plugin_large_repository_message),
            confirmText = stringResource(R.string.plugin_continue_download),
            onConfirm = { scope.launchPresenterAction { presenter.confirmRepositoryDownload() } },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { scope.launchPresenterAction { presenter.cancelRepositoryDownload() } },
        )
    }
    state.pendingInstall?.takeIf { state.gitHubInstall == null }?.let { review ->
        PluginInstallReviewDialog(
            review = review,
            busy = state.busy,
            error = state.error,
            onConfirm = { addDefaultTabs -> scope.launchPresenterAction { presenter.confirmInstall(addDefaultTabs) } },
            onCancel = { scope.launchPresenterAction { presenter.cancelInstall() } },
        )
    }
    if (pendingUninstall != null || pendingAuthored != null) {
        dev.dimension.flare.ui.component.CouiConfirmDialog(
            onDismissRequest = { pendingUninstallId = null },
            title = stringResource(R.string.plugin_uninstall_confirm_title),
            message =
                stringResource(
                    if (pendingAuthored != null) R.string.plugin_ai_delete_message else R.string.plugin_uninstall_confirm_message,
                    pendingAuthored?.let { "${it.name}\n${it.id}" } ?: pendingUninstall?.nameText?.resolveText().orEmpty(),
                ),
            confirmText = stringResource(R.string.plugin_uninstall),
            onConfirm = {
                val pluginId = requireNotNull(pendingUninstallId)
                pendingUninstallId = null
                scope.launchPresenterAction { presenter.uninstall(pluginId) }
            },
            confirmEnabled = !state.busy,
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { pendingUninstallId = null },
        )
    }

    InstalledPluginsScreen(
        state = state,
        checkingUpdates = checkingUpdates,
        onBack = onBack,
        onOpenMarketplace = onOpenMarketplace,
        onGitHubInstall = presenter::openGitHubInstall,
        onCreateWithAI = onCreateWithAI,
        onFileInstall = { picker.launch(arrayOf("*/*")) },
        onCheckUpdates = { checkUpdates() },
        onRebuildIndex = { scope.launchPresenterAction { presenter.rebuildIndex() } },
        onCleanup = { scope.launchPresenterAction { presenter.cleanup() } },
        onSettings = onSettings,
        onExtensions = onExtensions,
        onCancelPluginUpdate = { id -> scope.launchPresenterAction { presenter.cancelPluginUpdate(id) } },
        onUninstall = { pendingUninstallId = it },
        onUpdate = { id -> scope.launchPresenterAction { presenter.inspectGitHubUpdate(id) } },
        onRetryRuntime = { id -> scope.launchPresenterAction { presenter.retryRuntime(id) } },
        onToggleTimelineProcessor = presenter::setTimelineProcessorEnabled,
    )
}

@Composable
internal fun AndroidPluginMarketplaceScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val state by producePresenter("plugin_marketplace") { remember { PluginMarketplacePresenter() }.invoke() }

    if (state.needsRepositoryDownloadConfirmation) {
        dev.dimension.flare.ui.component.CouiConfirmDialog(
            onDismissRequest = { scope.launchPresenterAction { state.cancelRepositoryDownload() } },
            title = stringResource(R.string.plugin_large_repository_title),
            message = stringResource(R.string.plugin_large_repository_message),
            confirmText = stringResource(R.string.plugin_continue_download),
            onConfirm = { scope.launchPresenterAction { state.confirmRepositoryDownload() } },
            dismissText = stringResource(android.R.string.cancel),
            onDismiss = { scope.launchPresenterAction { state.cancelRepositoryDownload() } },
        )
    }
    state.pendingInstall?.let { review ->
        PluginInstallReviewDialog(
            review = review,
            busy = state.busy,
            error = state.error,
            onConfirm = { addDefaultTabs -> scope.launchPresenterAction { state.confirmInstall(addDefaultTabs) } },
            onCancel = { scope.launchPresenterAction { state.cancelInstall() } },
        )
    }

    Box(Modifier.fillMaxSize()) {
        PluginMarketplaceScreen(
            state = state,
            onBack = onBack,
            onManage = onBack,
        )
        if (state.busy) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InstalledPluginsScreen(
    state: PluginManagementStateV1,
    checkingUpdates: Boolean,
    onBack: () -> Unit,
    onOpenMarketplace: () -> Unit,
    onGitHubInstall: () -> Unit,
    onCreateWithAI: () -> Unit,
    onFileInstall: () -> Unit,
    onCheckUpdates: () -> Unit,
    onRebuildIndex: () -> Unit,
    onCleanup: () -> Unit,
    onSettings: (String) -> Unit,
    onExtensions: (String) -> Unit,
    onCancelPluginUpdate: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onUpdate: (String) -> Unit,
    onRetryRuntime: (String) -> Unit,
    onToggleTimelineProcessor: (String, Boolean) -> Unit = { _, _ -> },
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    FlareScaffold(
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = {
                    // autoSize：大字号/大标题场景下按可用宽度自动缩小字号，
                    // 既保持单行（1.9.12 的换行修复），也不再两端截断显示不全。
                    Text(
                        stringResource(R.string.settings_plugins_title),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = 20.sp,
                            maxFontSize = 40.sp,
                            stepSize = 1.sp,
                        ),
                    )
                },
                navigationIcon = { BackButton(onBack = onBack) },
                actions = {
                    PluginAddMenu(
                        busy = state.busy,
                        agentEnabled = LocalTimelineAppearance.current.aiConfig.agent,
                        onGitHubInstall = onGitHubInstall,
                        onCreateWithAI = onCreateWithAI,
                        onFileInstall = onFileInstall,
                    )
                    IconButton(onClick = onOpenMarketplace, enabled = !state.busy) {
                        FAIcon(FontAwesomeIcons.Solid.Store, contentDescription = stringResource(R.string.plugin_marketplace))
                    }
                    PluginManagementMenu(
                        state = state,
                        onCheckUpdates = onCheckUpdates,
                        onRebuildIndex = onRebuildIndex,
                        onCleanup = onCleanup,
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { padding ->
        RefreshContainer(
            isRefreshing = state.busy || checkingUpdates,
            onRefresh = onCheckUpdates,
            indicatorPadding = padding,
            modifier = Modifier.fillMaxSize(),
            content = {
                PluginManagementList(
                    state = state,
                    onSettings = onSettings,
                    onExtensions = onExtensions,
                    onCancelPluginUpdate = onCancelPluginUpdate,
                    onUninstall = onUninstall,
                    onUpdate = onUpdate,
                    onRetryRuntime = onRetryRuntime,
                    onToggleTimelineProcessor = onToggleTimelineProcessor,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(bottom = 16.dp),
                )
            },
        )
    }
}

@Composable
internal fun PluginMarketplaceScreen(
    state: PluginMarketplacePresenter.State,
    onBack: () -> Unit,
    onManage: () -> Unit,
) {
    val query = rememberTextFieldState()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val currentState by rememberUpdatedState(state)
    LaunchedEffect(query) {
        snapshotFlow { query.text.toString() }.collect { currentState.setQuery(it) }
    }
    val results = @Composable {
        PluginMarketplaceList(
            state = state,
            onInstall = { entry ->
                keyboard?.hide()
                scope.launch {
                    scope.launchPresenterAction { currentState.inspectMarketplace(entry) }
                }
            },
            onManage = onManage,
            modifier = Modifier.fillMaxSize().imePadding(),
        )
    }
    FlareScaffold(
        topBar = {
            // COUI 搜索顶栏：渐变模糊 + 独立凝光返回键 + 库搜索栏（展开后内置「取消」胶囊）。
            var couiExpanded by remember { mutableStateOf(false) }
            dev.dimension.flare.ui.component.CouiSearchTopBar(
                query = query.text.toString(),
                onQueryChange = { new ->
                    query.edit {
                        delete(0, length)
                        append(new)
                    }
                },
                expanded = couiExpanded,
                onExpandedChange = { couiExpanded = it },
                onSearch = {
                    keyboard?.hide()
                },
                onBack = onBack,
                placeholder = stringResource(R.string.plugin_marketplace_search),
                // 第 8 项：插件仓库页搜索栏屏幕边距 16dp。
                horizontalPadding = 0.dp,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) { results() }
    }
}

internal fun configurationLocaleTag(configuration: Configuration): String =
    if (configuration.locales.isEmpty) Locale.language else configuration.locales[0].toLanguageTag()

@Composable
internal fun PluginMarketplaceList(
    state: PluginMarketplacePresenter.State,
    onInstall: (PluginMarketplaceEntryV1) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val localeTag = configurationLocaleTag(LocalConfiguration.current)
    RefreshContainer(
        isRefreshing = state.isRefreshing,
        onRefresh = state::refresh,
        modifier = modifier,
        content = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding =
                    androidx.compose.foundation.layout
                        .PaddingValues(bottom = 16.dp),
            ) {
                if (state.query.isBlank() && state.items.isSuccess()) {
                    item(key = "marketplace-community-notice") {
                        Box(Modifier.padding(bottom = 8.dp)) {
                            CouiSettingsGroup {
                                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FAIcon(FontAwesomeIcons.Solid.CircleInfo, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = stringResource(R.string.plugin_marketplace_community_notice),
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
                state.error?.let { error ->
                    item(key = "marketplace-install-error") {
                        Text(
                            "${stringResource(R.string.plugin_operation_failed)}: ${error.take(512)}",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                itemsIndexed(
                    state = state.items,
                    key = { it.id },
                    loadingCount = 1,
                    loadingContent = { _, _ ->
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    },
                    errorContent = {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.plugin_marketplace_failed), color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = { (state.items as? PagingState.Error)?.onRetry?.invoke() }) {
                                Text(stringResource(R.string.plugin_retry))
                            }
                        }
                    },
                    emptyContent = {
                        ListEmptyView(
                            text =
                                stringResource(
                                    if (state.query.isBlank()) R.string.plugin_marketplace_empty else R.string.empty_search_results,
                                ),
                            icon =
                                if (state.query.isBlank()) {
                                    FontAwesomeIcons.Solid.PuzzlePiece
                                } else {
                                    FontAwesomeIcons.Solid.MagnifyingGlass
                                },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        )
                    },
                ) { index, itemCount, entry ->
                    Column(
                        modifier = Modifier.animateItem().couiCardSegment(index, itemCount),
                    ) {
                        if (index > 0) CouiSettingsDivider()
                        MarketplacePluginEntryRow(
                            state = state,
                            entry = entry,
                            localeTag = localeTag,
                            uriHandler = uriHandler,
                            onInstall = onInstall,
                            onManage = onManage,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun MarketplacePluginEntryRow(
    state: PluginMarketplacePresenter.State,
    entry: PluginMarketplaceEntryV1,
    localeTag: String,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    onInstall: (PluginMarketplaceEntryV1) -> Unit,
    onManage: () -> Unit,
) {
    val iconPath by produceState<String?>(null, entry.icon) { value = state.icon(entry) }
    val managed = state.isManaged(entry.id)
    val repositoryUrl = entry.repositoryWebUrl.takeIf(String::isNotEmpty)
    val localizedName = entry.localizedName(localeTag)
    val localizedDescription = entry.localizedDescription(localeTag)
    PluginListRow(
        name = localizedName,
        iconPath = iconPath,
        source = entry.repositoryFullName,
        sourceUrl = repositoryUrl,
        version = entry.version,
        updatedAt = entry.updatedAt,
        description = localizedDescription,
        marketplaceLayout = true,
        actions = {
            // 原生 COUI 一级胶囊按钮；按钮统一 backdrop = null 走纯色材质，
            // 避免独立采样层在按压拖动后原位残留深色底，并保证文字清晰可见。
            val buttonTint = MaterialTheme.colorScheme.primary
            val buttonBackdrop: com.itos.coui.backdrop.CouiBackdrop? = null
            val buttonText =
                stringResource(
                    if (managed) R.string.plugin_marketplace_manage else R.string.plugin_marketplace_install,
                )
            com.itos.coui.button.Button(
                onClick = { if (managed) onManage() else onInstall(entry) },
                enabled = if (managed) true else state.canInstall,
                dark = com.itos.coui.theme.LocalCouiDarkTheme.current == true,
                style = com.itos.coui.button.CouiButtonStyle.Primary,
                colors = com.itos.coui.button.CouiButtonDefaults.primaryColors(buttonTint),
                themeTint = buttonTint,
                backdrop = buttonBackdrop,
                contentPadding =
                    androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 14.dp,
                        vertical = 0.dp,
                    ),
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .height(40.dp),
            ) {
                Text(
                    text = buttonText,
                    color = com.itos.coui.theme.LocalCouiContentColor.current,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            if (repositoryUrl != null) {
                var showsMenu by remember { mutableStateOf(false) }
                val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
                Box {
                    IconButton(
                        onClick = { menuAnchor.open { showsMenu = true } },
                        modifier = Modifier.couiMenuAnchor(menuAnchor),
                    ) {
                        FAIcon(
                            FontAwesomeIcons.Solid.EllipsisVertical,
                            contentDescription = "${stringResource(R.string.more)}: $localizedName",
                        )
                    }
                    // COUI 原厂菜单（图三样式）。
                    dev.dimension.flare.ui.component.CouiDropdownMenu(
                        expanded = showsMenu,
                        onDismissRequest = { showsMenu = false },
                        anchor = menuAnchor,
                        onItemClick = { uriHandler.openUri(repositoryUrl) },
                        items =
                            listOf(
                                dev.dimension.flare.ui.component.CouiDropdownItem(
                                    value = Unit,
                                    label = stringResource(R.string.plugin_marketplace_repository),
                                    icon = FontAwesomeIcons.Solid.Globe,
                                ),
                            ),
                    )
                }
            }
        },
        details = {
            if (managed && !state.isInstalled(entry.id)) {
                Text(stringResource(R.string.plugin_marketplace_local), style = MaterialTheme.typography.bodySmall)
            }
        },
    )
}

@Composable
internal fun PluginAddMenu(
    busy: Boolean,
    agentEnabled: Boolean,
    onGitHubInstall: () -> Unit,
    onCreateWithAI: () -> Unit,
    onFileInstall: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    Box {
        IconButton(
            enabled = !busy,
            onClick = { menuAnchor.open { expanded = true } },
            modifier = Modifier.couiMenuAnchor(menuAnchor),
        ) {
            FAIcon(FontAwesomeIcons.Solid.Plus, contentDescription = stringResource(R.string.plugin_add))
        }
        // COUI 原厂菜单（图三样式）。
        dev.dimension.flare.ui.component.CouiDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchor = menuAnchor,
            onItemClick = { action ->
                when (action) {
                    "github" -> onGitHubInstall()
                    "ai" -> onCreateWithAI()
                    "file" -> onFileInstall()
                }
            },
            items =
                buildList {
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "github",
                            label = stringResource(R.string.plugin_install_github),
                        ),
                    )
                    if (agentEnabled) {
                        add(
                            dev.dimension.flare.ui.component.CouiDropdownItem(
                                value = "ai",
                                label = stringResource(R.string.plugin_ai_create),
                            ),
                        )
                    }
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "file",
                            label = stringResource(R.string.plugin_install),
                        ),
                    )
                },
        )
    }
}

@Composable
internal fun PluginManagementMenu(
    state: PluginManagementStateV1,
    onCheckUpdates: () -> Unit,
    onRebuildIndex: () -> Unit,
    onCleanup: () -> Unit,
) {
    var showsMaintenanceMenu by remember { mutableStateOf(false) }
    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    Box {
        IconButton(
            enabled = !state.busy,
            onClick = { menuAnchor.open { showsMaintenanceMenu = true } },
            modifier = Modifier.couiMenuAnchor(menuAnchor),
        ) {
            FAIcon(
                imageVector = FontAwesomeIcons.Solid.EllipsisVertical,
                contentDescription = stringResource(R.string.more),
            )
        }
        // COUI 原厂菜单（图三样式）。
        dev.dimension.flare.ui.component.CouiDropdownMenu(
            expanded = showsMaintenanceMenu,
            onDismissRequest = { showsMaintenanceMenu = false },
            anchor = menuAnchor,
            onItemClick = { action ->
                when (action) {
                    "updates" -> onCheckUpdates()
                    "rebuild" -> onRebuildIndex()
                    "cleanup" -> onCleanup()
                }
            },
            items =
                buildList {
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "updates",
                            label = stringResource(R.string.plugin_check_updates),
                            enabled = state.plugins.any { it.sourceUrl != null },
                        ),
                    )
                    if (state.canRebuildIndex) {
                        add(
                            dev.dimension.flare.ui.component.CouiDropdownItem(
                                value = "rebuild",
                                label = stringResource(R.string.plugin_rebuild_index),
                            ),
                        )
                    }
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "cleanup",
                            label = stringResource(R.string.plugin_cleanup),
                            enabled = !state.canRebuildIndex,
                        ),
                    )
                },
        )
    }
}

@Composable
private fun PluginInstallReviewDialog(
    review: PluginInstallReviewV1,
    busy: Boolean,
    error: String?,
    onConfirm: (Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    var addDefaultTabs by remember(review.pluginId) { mutableStateOf(true) }
    dev.dimension.flare.ui.component.CouiContentDialog(
        onDismissRequest = { if (!busy) onCancel() },
        title = "${review.name} ${review.version}",
        confirmText = stringResource(R.string.plugin_confirm_install),
        onConfirm = { onConfirm(addDefaultTabs) },
        confirmEnabled = !busy,
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = onCancel.takeIf { !busy } ?: {},
        content = {
            // 弹窗内容槽自身可滚动，内层不再套 verticalScroll（否则无界高度崩溃）。
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PluginInstallReviewContent(
                    review = review,
                    addDefaultTabs = addDefaultTabs,
                    onAddDefaultTabsChange = { addDefaultTabs = it },
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.plugin_install_error, error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
    )
}

@Composable
private fun PluginInstallReviewContent(
    review: PluginInstallReviewV1,
    addDefaultTabs: Boolean,
    onAddDefaultTabsChange: (Boolean) -> Unit,
) {
    Text(
        stringResource(
            if (review.sourceUrl ==
                null
            ) {
                R.string.plugin_unverified_warning
            } else {
                R.string.plugin_unverified_github_warning
            },
        ),
        color = MaterialTheme.colorScheme.error,
    )
    review.sourceUrl?.let { Text(it) }
    if (review.capabilities.isNotEmpty()) {
        Text(stringResource(R.string.plugin_capabilities), style = MaterialTheme.typography.titleSmall)
        review.capabilities.forEach { Text("• $it") }
    }
    if (review.permissions.isNotEmpty()) {
        Text(stringResource(R.string.plugin_permissions), style = MaterialTheme.typography.titleSmall)
        review.permissions.forEach { permission ->
            Text("• ${permission.localizedDescription()}")
        }
    }
    review.warnings
        .filterNot { it.type == PluginInstallWarningTypeV1.UnverifiedLocal }
        .forEach { Text("• ${it.localizedMessage()}") }
    if (review.canAutoAddDefaultTabs) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = addDefaultTabs,
                        role = Role.Checkbox,
                        onValueChange = onAddDefaultTabsChange,
                    ).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(checked = addDefaultTabs, onCheckedChange = null)
            Column {
                Text(stringResource(R.string.plugin_install_auto_add_tabs))
                Text(
                    review.defaultGuestTabTitles.joinToString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun PluginPermission.localizedDescription(): String {
    if (type == dev.dimension.flare.data.model.PluginPermissionType.MediaNetwork) {
        return stringResource(R.string.plugin_permission_media_network)
    }
    if (type == dev.dimension.flare.data.model.PluginPermissionType.TimelinePostAccess) {
        return stringResource(R.string.plugin_permission_timeline_post_access)
    }
    if (type == dev.dimension.flare.data.model.PluginPermissionType.AccountHttpOrigin) {
        val displayOrigin =
            if (origin ==
                PluginAbiV1.ACCOUNT_ORIGIN
            ) {
                stringResource(R.string.plugin_permission_account_origin_label)
            } else {
                origin
            }
        return stringResource(R.string.plugin_permission_account_http_origin, platformId.orEmpty(), displayOrigin)
    }
    if (type == dev.dimension.flare.data.model.PluginPermissionType.HttpOrigin) {
        return stringResource(R.string.plugin_permission_http_origin, origin)
    }
    val accountRelativePath =
        origin
            .takeIf { it == PluginAbiV1.ACCOUNT_ORIGIN || it.startsWith("${PluginAbiV1.ACCOUNT_ORIGIN}/") }
            ?.removePrefix(PluginAbiV1.ACCOUNT_ORIGIN)
    val displayOrigin =
        if (accountRelativePath != null) {
            stringResource(R.string.plugin_permission_account_origin_label) + accountRelativePath
        } else {
            origin
        }
    return cookieName?.let {
        stringResource(R.string.plugin_permission_cookie, displayOrigin, it)
    } ?: if (accountRelativePath != null) {
        stringResource(R.string.plugin_permission_account_origin)
    } else {
        stringResource(R.string.plugin_permission_auth_origin, displayOrigin)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun GitHubInstallDialog(
    state: PluginManagementStateV1,
    onInstall: (String) -> Unit,
    onConfirm: (Boolean) -> Unit,
    onConfirmDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onUrlChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    val install = state.gitHubInstall ?: return
    val review = state.pendingInstall
    var addDefaultTabs by remember(review?.pluginId) { mutableStateOf(true) }
    val largeRepository = state.needsRepositoryDownloadConfirmation
    val dismiss = if (largeRepository) onCancelDownload else onDismiss
    if (!largeRepository && review == null) {
        // 输入型弹窗统一走 COUI 原生：打开即拉起键盘。
        dev.dimension.flare.ui.component.CouiInputDialog(
            title = stringResource(R.string.plugin_install_github),
            value = url,
            onValueChange = {
                url = it
                onUrlChanged()
            },
            onDismiss = dismiss,
            onConfirm = { onInstall(url) },
            placeholder = "https://github.com/owner/repository",
            confirmEnabled = !install.busy && url.isNotBlank(),
        )
        return
    }
    dev.dimension.flare.ui.component.CouiContentDialog(
        onDismissRequest = { if (!install.busy) dismiss() },
        title =
            if (largeRepository) {
                stringResource(R.string.plugin_large_repository_title)
            } else {
                review?.let { "${it.name} ${it.version}" } ?: stringResource(R.string.plugin_install_github)
            },
        confirmText = stringResource(if (largeRepository) R.string.plugin_continue_download else R.string.plugin_confirm_install),
        onConfirm = {
            if (largeRepository) {
                onConfirmDownload()
            } else if (review == null) {
                onInstall(url)
            } else {
                onConfirm(addDefaultTabs)
            }
        },
        confirmEnabled = !install.busy && (largeRepository || review != null || url.isNotBlank()),
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = dismiss.takeIf { !install.busy } ?: {},
        content = {
            // 弹窗内容槽自身可滚动，内层不再套 verticalScroll（否则无界高度崩溃）。
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (largeRepository) {
                    Text(stringResource(R.string.plugin_large_repository_message))
                } else if (review == null) {
                    dev.dimension.flare.ui.component.CouiInputField(
                        value = url,
                        onValueChange = {
                            url = it
                            onUrlChanged()
                        },
                        label = { Text(stringResource(R.string.plugin_github_repository)) },
                        placeholder = { Text("https://github.com/owner/repository") },
                        supportingText = { Text(stringResource(R.string.plugin_github_path_hint)) },
                        singleLine = true,
                        enabled = !install.busy,
                    )
                } else {
                    PluginInstallReviewContent(
                        review = review,
                        addDefaultTabs = addDefaultTabs,
                        onAddDefaultTabsChange = { addDefaultTabs = it },
                    )
                }
                install.error?.let { Text(it.take(512), color = MaterialTheme.colorScheme.error) }
                if (install.busy) {
                    LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
    )
}

@Composable
internal fun PluginManagementList(
    state: PluginManagementStateV1,
    onSettings: (String) -> Unit,
    onCancelPluginUpdate: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onUpdate: (String) -> Unit,
    onRetryRuntime: (String) -> Unit,
    modifier: Modifier = Modifier,
    onExtensions: (String) -> Unit = {},
    onToggleTimelineProcessor: (String, Boolean) -> Unit = { _, _ -> },
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item(key = "beta-notice") {
            CouiSettingsGroup {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FAIcon(FontAwesomeIcons.Solid.CircleInfo, contentDescription = null, modifier = Modifier.size(20.dp))
                    val linkText = stringResource(R.string.plugin_report_issue)
                    val description = stringResource(R.string.plugin_beta_description, linkText)
                    Text(
                        text =
                            buildAnnotatedString {
                                append(description)
                                val start = description.indexOf(linkText)
                                if (start >= 0) {
                                    addLink(
                                        LinkAnnotation.Url(
                                            "https://github.com/chain355/Flare/issues",
                                            TextLinkStyles(
                                                SpanStyle(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    textDecoration = TextDecoration.Underline,
                                                ),
                                            ),
                                        ),
                                        start,
                                        start + linkText.length,
                                    )
                                }
                            },
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (state.error != null) {
            item(key = "operation-error") {
                MessageItem(
                    title = "${stringResource(R.string.plugin_operation_failed)}: ${state.error.orEmpty().take(512)}",
                    isError = true,
                )
            }
        }
        state.issues.forEach { issue ->
            item(key = "issue:${issue.code}:${issue.pluginId}") {
                MessageItem(
                    title =
                        if (issue.code ==
                            "update.failed"
                        ) {
                            "${issue.pluginId}: ${issue.message.take(512)}"
                        } else {
                            pluginIssueMessage(issue.code)
                        },
                    isError = true,
                )
            }
        }
        state.runtimeIssues.forEach { issue ->
            item(key = "runtime:${issue.pluginId}") {
                CouiSettingsGroup {
                    CouiSettingsRawItem(
                        title = { Text(runtimeIssueMessage(issue.code)) },
                        summary = { Text(issue.pluginId) },
                        onClick = {},
                        trailing = {
                            TextButton(
                                enabled = !state.busy,
                                onClick = { onRetryRuntime(issue.pluginId) },
                            ) {
                                Text(stringResource(R.string.plugin_retry))
                            }
                        },
                    )
                }
            }
        }
        if (state.items.isEmpty()) {
            item(key = "empty") {
                CouiSettingsGroup {
                    CouiSettingsItem(
                        title = stringResource(R.string.plugin_empty),
                        summary = stringResource(R.string.settings_plugins_subtitle),
                    )
                }
            }
        } else {
            item(key = "installed-plugins") {
                CouiSettingsGroup {
                    state.items.forEachIndexed { index, plugin ->
                        if (index > 0) CouiSettingsDivider()
                        PluginItem(
                            plugin = plugin,
                            busy = state.busy,
                            onSettings = onSettings,
                            onExtensions = onExtensions,
                            onCancelUpdate = onCancelPluginUpdate,
                            onUninstall = onUninstall,
                            onUpdate = onUpdate,
                            onToggleTimelineProcessor = onToggleTimelineProcessor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PluginItem(
    plugin: PluginManagementItemV1,
    busy: Boolean,
    onSettings: (String) -> Unit,
    onCancelUpdate: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onUpdate: (String) -> Unit,
    onExtensions: (String) -> Unit = {},
    onToggleTimelineProcessor: (String, Boolean) -> Unit = { _, _ -> },
) {
    val name = plugin.nameText.resolveText().ifBlank { stringResource(R.string.plugin_ai_untitled) }
    val authoring = plugin.authoring
    val authoredSource = authoring?.let { stringResource(R.string.plugin_ai_source_revision, it.revision) }
    val sourceUrl = plugin.repositoryWebUrl
    val uriHandler = LocalUriHandler.current
    PluginListRow(
        name = name,
        iconPath = plugin.iconPath,
        source = plugin.repositoryFullName ?: plugin.sourceUrl ?: authoredSource ?: stringResource(R.string.plugin_local_import),
        sourceUrl = sourceUrl,
        version = plugin.version,
        updatedAt = plugin.updatedAt,
        actions = {
            if (plugin.availableUpdate != null) {
                Button(
                    enabled = !busy,
                    onClick = { onUpdate(plugin.pluginId) },
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = ButtonDefaults.ExtraSmallContentPadding,
                ) {
                    Text(stringResource(R.string.plugin_update))
                }
            }
            if (authoring?.canCancelUpdate == true) {
                OutlinedButton(
                    enabled = !busy,
                    onClick = { onCancelUpdate(plugin.pluginId) },
                    modifier = Modifier.weight(1f, fill = false),
                    contentPadding = ButtonDefaults.ExtraSmallContentPadding,
                ) {
                    Text(stringResource(R.string.plugin_ai_stop))
                }
            }
            PluginItemMenu(
                pluginId = plugin.pluginId,
                name = name,
                version = plugin.version,
                busy = busy,
                onUninstall = { onUninstall(plugin.pluginId) },
                onSettings = if (plugin.hasSettings) ({ onSettings(plugin.pluginId) }) else null,
                onExtensions = if (plugin.hasPlatformExtension) ({ onExtensions(plugin.pluginId) }) else null,
                onOpenRepository = sourceUrl?.let { { uriHandler.openUri(it) } },
            )
        },
        details = {
            if (authoring != null) {
                if (plugin.sourceUrl != null && authoredSource != null) Text(authoredSource, style = MaterialTheme.typography.bodySmall)
                if (authoring.phase != PluginAuthoringPhase.Idle && authoring.phase != PluginAuthoringPhase.Applied) {
                    Text(pluginAuthoringLabel(authoring.phase))
                }
                authoring.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            if (plugin.hasTimelineProcessor) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .toggleable(
                                value = plugin.timelineProcessorEnabled,
                                enabled = !busy,
                                role = Role.Switch,
                                onValueChange = { enabled -> onToggleTimelineProcessor(plugin.pluginId, enabled) },
                            ).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.plugin_timeline_processor_toggle),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    Switch(
                        checked = plugin.timelineProcessorEnabled,
                        enabled = !busy,
                        onCheckedChange = null,
                    )
                }
            }
        },
    )
}

private fun pluginExportFileName(name: String, version: String, pluginId: String): String {
    val base = name.takeIf { it.isNotBlank() }?.takeIf { it.none { ch -> ch in "/\\:*?\"<>|" } } ?: pluginId
    val suffix = version.takeIf { it.isNotBlank() }?.let { "_v$it" } ?: ""
    return "$base$suffix.fpp"
}

private fun exportPluginToDownloads(context: android.content.Context, fileName: String, bytes: ByteArray) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Unable to create download entry")
        try {
            resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Unable to open download stream")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } catch (error: Exception) {
            resolver.delete(uri, null, null)
            throw error
        }
    } else {
        @Suppress("DEPRECATION")
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists()) dir.mkdirs()
        File(dir, fileName).writeBytes(bytes)
    }
}

@Composable
internal fun PluginItemMenu(
    pluginId: String,
    name: String,
    version: String,
    busy: Boolean,
    onUninstall: () -> Unit,
    onSettings: (() -> Unit)?,
    onExtensions: (() -> Unit)? = null,
    onOpenRepository: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subsystem = koinGet<PluginSubsystemV1>()
    var exporting by remember { mutableStateOf(false) }
    val exportLabel = stringResource(R.string.plugin_export)
    val shareLabel = stringResource(R.string.plugin_share)
    fun loadPackage(): ByteArray? = subsystem.installedPackageBytes(pluginId)
    fun exportPlugin() {
        if (exporting) return
        exporting = true
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = loadPackage() ?: error("Plugin package unavailable")
                    exportPluginToDownloads(context, pluginExportFileName(name, version, pluginId), bytes)
                }
            }
            exporting = false
            Toast.makeText(
                context,
                if (result.isSuccess) context.getString(R.string.plugin_export_success, Environment.DIRECTORY_DOWNLOADS) else context.getString(R.string.plugin_export_failed),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    fun sharePlugin() {
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val bytes = loadPackage() ?: error("Plugin package unavailable")
                    val dir = File(context.cacheDir, "shared-plugins").apply { mkdirs() }
                    val file = File(dir, pluginExportFileName(name, version, pluginId))
                    file.writeBytes(bytes)
                    FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
                }
            }
            result.onSuccess { uri ->
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, name)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, shareLabel))
            }.onFailure {
                Toast.makeText(context, context.getString(R.string.plugin_share_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }
    Box {
        IconButton(
            enabled = !busy,
            onClick = { menuAnchor.open { expanded = true } },
            modifier = Modifier.couiMenuAnchor(menuAnchor),
        ) {
            FAIcon(FontAwesomeIcons.Solid.EllipsisVertical, contentDescription = "${stringResource(R.string.more)}: $name")
        }
        // COUI 原厂菜单（图三样式）：红色危险项以强调色图标呈现。
        dev.dimension.flare.ui.component.CouiDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchor = menuAnchor,
            onItemClick = { action ->
                when (action) {
                    "repo" -> onOpenRepository?.invoke()
                    "export" -> exportPlugin()
                    "share" -> sharePlugin()
                    "extensions" -> onExtensions?.invoke()
                    "settings" -> onSettings?.invoke()
                    "uninstall" -> onUninstall()
                }
            },
            items =
                buildList {
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "repo",
                            label =
                                if (onOpenRepository != null) {
                                    stringResource(R.string.plugin_marketplace_repository)
                                } else {
                                    pluginId
                                },
                            icon = FontAwesomeIcons.Solid.Globe,
                            enabled = onOpenRepository != null,
                        ),
                    )
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "export",
                            label = exportLabel,
                            icon = FontAwesomeIcons.Solid.Download,
                            enabled = !busy && !exporting,
                        ),
                    )
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "share",
                            label = shareLabel,
                            icon = FontAwesomeIcons.Solid.ShareNodes,
                            enabled = !busy,
                        ),
                    )
                    if (onExtensions != null) {
                        add(
                            dev.dimension.flare.ui.component.CouiDropdownItem(
                                value = "extensions",
                                label = stringResource(R.string.plugin_extension_title),
                                icon = FontAwesomeIcons.Solid.PuzzlePiece,
                                enabled = !busy,
                            ),
                        )
                    }
                    if (onSettings != null) {
                        add(
                            dev.dimension.flare.ui.component.CouiDropdownItem(
                                value = "settings",
                                label = stringResource(R.string.settings_title),
                                icon = FontAwesomeIcons.Solid.Gear,
                                enabled = !busy,
                            ),
                        )
                    }
                    add(
                        dev.dimension.flare.ui.component.CouiDropdownItem(
                            value = "uninstall",
                            label = stringResource(R.string.plugin_uninstall),
                            icon = FontAwesomeIcons.Solid.Trash,
                            danger = true,
                            enabled = !busy,
                        ),
                    )
                },
        )
    }
}

@Composable
private fun MessageItem(
    title: String,
    isError: Boolean,
) {
    CouiSettingsGroup {
        CouiSettingsRawItem(
            title = {
                Text(
                    title,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            },
            onClick = {},
        )
    }
}

@Composable
private fun pluginIssueMessage(code: String): String =
    stringResource(
        when (code) {
            "index.corrupt" -> R.string.plugin_issue_index_corrupt
            "package.missing-or-changed", "icon.missing-or-changed" -> R.string.plugin_issue_files_missing
            "platform.conflict" -> R.string.plugin_issue_platform_conflict
            "platform.invalid" -> R.string.plugin_issue_platform_invalid
            else -> R.string.plugin_operation_failed
        },
    )

@Composable
private fun runtimeIssueMessage(code: String): String =
    stringResource(
        if (code == "runtime.paused") {
            R.string.plugin_runtime_paused
        } else {
            R.string.plugin_runtime_fatal
        },
    )

@Composable
private fun PluginInstallWarningV1.localizedMessage(): String {
    val prefix =
        stringResource(
            when (type) {
                PluginInstallWarningTypeV1.UnverifiedLocal -> R.string.plugin_unverified_warning
                PluginInstallWarningTypeV1.AddedPermission -> R.string.plugin_warning_added_permission
                PluginInstallWarningTypeV1.Downgrade -> R.string.plugin_warning_downgrade
                PluginInstallWarningTypeV1.SameVersionDifferentHash -> R.string.plugin_warning_changed_package
                PluginInstallWarningTypeV1.Compatibility -> R.string.plugin_warning_compatibility
                PluginInstallWarningTypeV1.SourceChanged -> R.string.plugin_warning_source_changed
                PluginInstallWarningTypeV1.TagMoved -> R.string.plugin_warning_tag_moved
            },
        )
    val localizedDetail =
        permission?.localizedDescription() ?: detail?.replace(
            PluginAbiV1.ACCOUNT_ORIGIN,
            stringResource(R.string.plugin_permission_account_origin_label),
        )
    return localizedDetail?.let { "$prefix: $it" } ?: prefix
}

private fun CoroutineScope.launchPresenterAction(action: suspend () -> Unit) {
    launch {
        try {
            action()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // The presenter publishes a localized-safe error state; also keep it in logcat.
            android.util.Log.w("FlarePlugin", "plugin action failed", error)
        }
    }
}
