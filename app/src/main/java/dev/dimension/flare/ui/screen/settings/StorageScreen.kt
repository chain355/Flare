package dev.dimension.flare.ui.screen.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.ChevronRight
import compose.icons.fontawesomeicons.solid.ClockRotateLeft
import compose.icons.fontawesomeicons.solid.Database
import compose.icons.fontawesomeicons.solid.FileImport
import compose.icons.fontawesomeicons.solid.FileLines
import compose.icons.fontawesomeicons.solid.Newspaper
import compose.icons.fontawesomeicons.solid.PhotoFilm
import compose.icons.fontawesomeicons.solid.ShareNodes
import dev.dimension.flare.R
import dev.dimension.flare.common.ComposeInAppNotification
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.CouiChoiceMenu
import dev.dimension.flare.ui.component.CouiConfirmDialog
import dev.dimension.flare.ui.component.CouiSelectArrowIcon
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.ThemeIconData
import dev.dimension.flare.ui.component.ThemedIcon
import dev.dimension.flare.ui.presenter.ExportDataPresenter
import dev.dimension.flare.ui.presenter.ImportDataPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.StoragePresenter
import dev.dimension.flare.ui.presenter.settings.StorageState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.tlaster.precompose.molecule.producePresenter
import org.koin.compose.koinInject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StorageScreen(
    onBack: () -> Unit,
    toAppLog: () -> Unit,
) {
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by producePresenter {
        storagePresenter(context = context)
    }
    val exportDiagnostics = rememberDiagnosticsExportAction()

    var showImportConfirmation by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var storageLimitMb by remember { mutableLongStateOf(StorageLimitEnforcer.limitMb(context)) }
    val limitBytes = storageLimitMb * 1024L * 1024L
    val usedBytes = state.cacheSizeBytes + state.imageCacheBytes

    if (showImportConfirmation) {
        CouiConfirmDialog(
            onDismissRequest = {
                showImportConfirmation = false
                pendingImportUri = null
            },
            title = stringResource(id = R.string.import_confirmation_title),
            message = stringResource(id = R.string.import_confirmation_message),
            confirmText = stringResource(id = android.R.string.ok),
            onConfirm = {
                pendingImportUri?.let { state.import(it) }
                showImportConfirmation = false
                pendingImportUri = null
            },
            dismissText = stringResource(id = android.R.string.cancel),
            onDismiss = {
                showImportConfirmation = false
                pendingImportUri = null
            },
        )
    }

    val exportLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
            onResult = { uri ->
                uri?.let { state.export(it) }
            },
        )
    val importLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
            onResult = { uri ->
                uri?.let {
                    pendingImportUri = it
                    showImportConfirmation = true
                }
            },
        )

    Box(modifier = Modifier.fillMaxSize()) {
        FlareScaffold(
            topBar = {
                FlareLargeFlexibleTopAppBar(
                    title = {
                        Text(text = stringResource(id = R.string.settings_storage_manage_data_title))
                    },
                    navigationIcon = {
                        BackButton(onBack = onBack)
                    },
                    scrollBehavior = topAppBarScrollBehavior,
                )
            },
            modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
        ) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(it)
                        .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CouiSettingsGroup(title = stringResource(id = R.string.settings_storage_manage_data_title)) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ThemedIcon(
                            imageVector = FontAwesomeIcons.Solid.Database,
                            contentDescription = null,
                            color = ThemeIconData.Color.DarkAmber,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.settings_storage_used_space),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "${formatStorageBytes(usedBytes)} / ${formatStorageBytes(limitBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.settings_storage_clear_all_cache),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier =
                                Modifier
                                    .clickable(enabled = !state.isClearingStorage) {
                                        state.clearAllCache()
                                    }
                                    .padding(vertical = 4.dp),
                        )
                    }
                    StorageUsageBar(
                        postBytes = state.cacheSizeBytes,
                        imageBytes = state.imageCacheBytes,
                        totalLimitBytes = limitBytes,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 14.dp),
                    )
                    CouiSettingsDivider()
                    StorageStatRow(
                        icon = FontAwesomeIcons.Solid.Newspaper,
                        iconColor = ThemeIconData.Color.SapphireBlue,
                        title = stringResource(id = R.string.settings_storage_post_cache),
                        summary =
                            stringResource(
                                id = R.string.settings_storage_post_cache_description,
                                state.statusCount,
                            ),
                        sizeText = formatStorageBytes(state.cacheSizeBytes),
                        actionText = stringResource(id = R.string.settings_storage_action_clear),
                        enabled = !state.isClearingStorage,
                        onAction = { state.clearPostCache() },
                    )
                    CouiSettingsDivider()
                    StorageStatRow(
                        icon = FontAwesomeIcons.Solid.PhotoFilm,
                        iconColor = ThemeIconData.Color.BurntUmber,
                        title = stringResource(id = R.string.settings_storage_image_cache),
                        summary = stringResource(id = R.string.settings_storage_image_cache_description),
                        sizeText = formatStorageBytes(state.imageCacheBytes),
                        actionText = stringResource(id = R.string.settings_storage_action_clear),
                        enabled = !state.isClearingStorage,
                        onAction = { state.clearImageCache() },
                    )
                    CouiSettingsDivider()
                    StorageStatRow(
                        icon = FontAwesomeIcons.Solid.ClockRotateLeft,
                        iconColor = ThemeIconData.Color.RoyalPurple,
                        title = stringResource(id = R.string.settings_storage_browsing_history),
                        summary = stringResource(id = R.string.settings_storage_browsing_history_description),
                        sizeText = stringResource(id = R.string.settings_storage_history_count, state.historyCount),
                        actionText = stringResource(id = R.string.settings_storage_action_clear),
                        enabled = !state.isClearingStorage,
                        onAction = { state.clearHistory() },
                    )
                    CouiSettingsDivider()
                    StorageLimitRow(
                        storageLimitMb = storageLimitMb,
                        onLimitSelected = { selected ->
                            storageLimitMb = selected
                            StorageLimitEnforcer.setLimitMb(context, selected)
                            scope.launch {
                                runCatching { StorageLimitEnforcer.enforceIfNeeded(context) }
                            }
                        },
                    )
                }

                CouiSettingsGroup {
                    CouiSettingsRawItem(
                        title = { Text(stringResource(id = R.string.settings_storage_export_data)) },
                        summary = { Text(stringResource(id = R.string.settings_storage_export_data_description)) },
                        onClick = { exportLauncher.launch("flare_data_export.json") },
                        icon = {
                            ThemedIcon(
                                imageVector = FontAwesomeIcons.Solid.ShareNodes,
                                contentDescription = null,
                                color = ThemeIconData.Color.ForestGreen,
                            )
                        },
                        trailing = {
                            FAIcon(
                                imageVector = FontAwesomeIcons.Solid.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    CouiSettingsDivider()
                    CouiSettingsRawItem(
                        title = { Text(stringResource(id = R.string.settings_storage_import_data)) },
                        summary = { Text(stringResource(id = R.string.settings_storage_import_data_description)) },
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        icon = {
                            ThemedIcon(
                                imageVector = FontAwesomeIcons.Solid.FileImport,
                                contentDescription = null,
                                color = ThemeIconData.Color.DeepTeal,
                            )
                        },
                        trailing = {
                            FAIcon(
                                imageVector = FontAwesomeIcons.Solid.ChevronRight,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    CouiSettingsDivider()
                    CouiSettingsRawItem(
                        title = { Text(stringResource(id = R.string.settings_storage_export_diagnostics)) },
                        summary = { Text(stringResource(id = R.string.settings_storage_export_diagnostics_description)) },
                        onClick = exportDiagnostics,
                        icon = {
                            ThemedIcon(
                                imageVector = FontAwesomeIcons.Solid.FileLines,
                                contentDescription = null,
                                color = ThemeIconData.Color.CharcoalGrey,
                            )
                        },
                    )
                }
            }
        }
        if (state.isClearingStorage) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.2f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun StorageLimitRow(
    storageLimitMb: Long,
    onLimitSelected: (Long) -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val menuAnchor = rememberCouiMenuAnchor()
    CouiSettingsRawItem(
        modifier = Modifier.couiMenuAnchor(menuAnchor),
        title = { Text(stringResource(id = R.string.settings_storage_limit)) },
        summary = { Text(stringResource(id = R.string.settings_storage_limit_summary)) },
        onClick = { menuAnchor.open { showMenu = true } },
        icon = {
            ThemedIcon(
                imageVector = FontAwesomeIcons.Solid.Database,
                contentDescription = null,
                color = ThemeIconData.Color.DarkAmber,
            )
        },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = formatStorageLimitMb(storageLimitMb))
                FAIcon(
                    imageVector = CouiSelectArrowIcon,
                    contentDescription = null,
                    modifier = Modifier.size(width = 12.dp, height = 20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CouiChoiceMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    items = StorageLimitEnforcer.LIMIT_OPTIONS_MB.map { it to formatStorageLimitMb(it) },
                    selectedKey = storageLimitMb,
                    onSelect = { onLimitSelected(it) },
                    anchor = menuAnchor,
                )
            }
        },
    )
}

@Composable
private fun StorageStatRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: ThemeIconData.Color,
    title: String,
    summary: String,
    sizeText: String,
    actionText: String,
    enabled: Boolean,
    onAction: () -> Unit,
) {
    CouiSettingsRawItem(
        title = { Text(text = title) },
        summary = { Text(text = summary) },
        onClick = onAction,
        enabled = enabled,
        icon = {
            ThemedIcon(
                imageVector = icon,
                contentDescription = null,
                color = iconColor,
            )
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = sizeText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = actionText,
                    color = if (enabled) Color(0xFF59C36A) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .clickable(enabled = enabled) { onAction() }
                            .padding(vertical = 4.dp),
                )
            }
        },
    )
}

@Composable
private fun StorageUsageBar(
    postBytes: Long,
    imageBytes: Long,
    totalLimitBytes: Long,
    modifier: Modifier = Modifier,
) {
    val usedBytes = postBytes + imageBytes
    val remaining = (totalLimitBytes - usedBytes).coerceAtLeast(0L)
    Row(
        modifier =
            modifier
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val segments =
            listOf(
                postBytes to Color(0xFF4F5BFF),
                imageBytes to Color(0xFF2F80ED),
            )
        segments.forEach { (bytes, color) ->
            if (bytes > 0L) {
                Box(
                    modifier =
                        Modifier
                            .weight(bytes.toFloat())
                            .fillMaxHeight()
                            .background(color),
                )
            }
        }
        if (remaining > 0L) {
            Box(
                modifier =
                    Modifier
                        .weight(remaining.toFloat())
                        .fillMaxHeight(),
            )
        }
    }
}

private fun formatStorageLimitMb(mb: Long): String =
    if (mb >= 1024L) {
        val gb = mb / 1024f
        if (gb == gb.toLong().toFloat()) "${gb.toLong()} GB" else String.format(Locale.US, "%.1f GB", gb)
    } else {
        "$mb MB"
    }

private fun formatStorageBytes(bytes: Long): String =
    when {
        bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }

@Composable
private fun storagePresenter(context: android.content.Context) =
    run {
        val presenter = remember { StoragePresenter() }
        val state = presenter.invoke()

        val notification = koinInject<ComposeInAppNotification>()
        val exportPresenter = remember { ExportDataPresenter() }
        val exportState = exportPresenter.body()
        val scope = rememberCoroutineScope()
        var isClearingStorageState by remember { mutableStateOf(false) }
        var cacheSizeBytesState by remember { mutableLongStateOf(0L) }
        var imageCacheBytesState by remember { mutableLongStateOf(0L) }
        var refreshTick by remember { mutableStateOf(0) }

        var importJson by remember { mutableStateOf<String?>(null) }
        val importPresenter = remember(importJson) { importJson?.let { ImportDataPresenter(it) } }
        val importState = importPresenter?.body()

        LaunchedEffect(importState) {
            importState?.let {
                try {
                    it.import()
                    notification.message(R.string.import_completed)
                } catch (e: Exception) {
                    notification.message(R.string.import_error)
                } finally {
                    importJson = null
                }
            }
        }

        fun refreshStats() {
            scope.launch {
                val dbFiles =
                    listOf(
                        File(context.cacheDir, "cache.db"),
                        File(context.cacheDir, "cache.db-wal"),
                        File(context.cacheDir, "cache.db-shm"),
                    )
                val newCacheSize =
                    withContext(Dispatchers.IO) {
                        dbFiles.sumOf { if (it.exists()) it.length() else 0L }
                    }
                val diskSize = context.imageLoader.diskCache?.size ?: 0L
                val mediaSize = runCatching { presenter.mediaCacheSize() }.getOrDefault(0L)
                cacheSizeBytesState = newCacheSize
                imageCacheBytesState = diskSize + mediaSize
            }
        }

        fun clearPostCacheAction() {
            if (isClearingStorageState) return
            scope.launch {
                isClearingStorageState = true
                try {
                    presenter.clearPostCacheSuspend()
                } finally {
                    isClearingStorageState = false
                }
                refreshTick += 1
            }
        }

        fun clearImageCacheAction() {
            if (isClearingStorageState) return
            scope.launch {
                isClearingStorageState = true
                try {
                    withContext(Dispatchers.IO) {
                        context.imageLoader.diskCache?.clear()
                        presenter.clearMediaCache()
                    }
                } finally {
                    isClearingStorageState = false
                }
                refreshTick += 1
            }
        }

        fun clearAllCacheAction() {
            if (isClearingStorageState) return
            scope.launch {
                isClearingStorageState = true
                try {
                    withContext(Dispatchers.IO) {
                        context.imageLoader.diskCache?.clear()
                        presenter.clearMediaCache()
                        presenter.clearCacheSuspend()
                    }
                } finally {
                    isClearingStorageState = false
                }
                refreshTick += 1
            }
        }

        fun clearHistoryAction() {
            if (isClearingStorageState) return
            scope.launch {
                isClearingStorageState = true
                try {
                    presenter.clearHistorySuspend()
                } finally {
                    isClearingStorageState = false
                }
                refreshTick += 1
            }
        }

        LaunchedEffect(Unit, refreshTick, state.statusCount, state.historyCount) {
            refreshStats()
        }

        object : StorageState by state {
            val cacheSizeBytes: Long = cacheSizeBytesState
            val imageCacheBytes: Long = imageCacheBytesState
            val isClearingStorage: Boolean = isClearingStorageState

            fun clearPostCache() = clearPostCacheAction()
            fun clearImageCache() = clearImageCacheAction()
            fun clearAllCache() = clearAllCacheAction()
            override fun clearHistory() = clearHistoryAction()

            fun export(uri: android.net.Uri) {
                scope.launch {
                    try {
                        val json = exportState.export()
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                                outputStream.write(json.toByteArray())
                            }
                        }
                        notification.message(R.string.save_completed)
                    } catch (e: Exception) {
                        notification.message(R.string.save_error)
                    }
                }
            }

            fun import(uri: android.net.Uri) {
                scope.launch {
                    val json =
                        withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                                    reader.readText()
                                }
                            }
                        }
                    importJson = json
                }
            }
        }
    }
