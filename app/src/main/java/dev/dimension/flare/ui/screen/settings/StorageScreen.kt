package dev.dimension.flare.ui.screen.settings

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.mutableIntStateOf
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
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.ChevronDown
import compose.icons.fontawesomeicons.solid.ChevronRight
import compose.icons.fontawesomeicons.solid.ChevronUp
import compose.icons.fontawesomeicons.solid.Database
import compose.icons.fontawesomeicons.solid.FileImport
import compose.icons.fontawesomeicons.solid.FileLines
import compose.icons.fontawesomeicons.solid.ShareNodes
import dev.dimension.flare.R
import dev.dimension.flare.common.ComposeInAppNotification
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.CouiConfirmDialog
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.presenter.ExportDataPresenter
import dev.dimension.flare.ui.presenter.ImportDataPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.DevModePresenter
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
    val devModeState by producePresenter("storage_diagnostics") {
        DevModePresenter().invoke()
    }

    var showImportConfirmation by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val prefs =
        remember {
            context.getSharedPreferences("flare_storage_settings", Context.MODE_PRIVATE)
        }
    var storageLimitMb by remember {
        mutableLongStateOf(prefs.getLong("limit_mb", 100L).coerceAtLeast(50L))
    }
    val limitBytes = storageLimitMb * 1024L * 1024L
    val historyBytes = state.historyCount * 512L
    val usedBytes = state.cacheSizeBytes + state.imageCacheBytes + historyBytes + state.attachmentsBytes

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

    val exportDiagnostics: () -> Unit = {
        scope.launch {
            val content = buildDiagnosticsExport(devModeState, context)
            val file = File(context.cacheDir, "flare-log-${System.currentTimeMillis()}.txt")
            runCatching {
                withContext(Dispatchers.IO) { file.writeText(content) }
            }.onSuccess {
                Toast.makeText(context, "已导出：${file.absolutePath}", Toast.LENGTH_LONG).show()
            }.onFailure {
                Toast.makeText(context, R.string.save_error, Toast.LENGTH_SHORT).show()
            }
        }
    }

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
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.Database,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.settings_storage_used_space),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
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
                        historyBytes = historyBytes,
                        attachmentBytes = state.attachmentsBytes,
                        totalLimitBytes = limitBytes,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 14.dp),
                    )
                    CouiSettingsDivider()
                    StorageStatRow(
                        dotColor = Color(0xFF4F5BFF),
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
                        dotColor = Color(0xFF2F80ED),
                        title = stringResource(id = R.string.settings_storage_image_cache),
                        summary = stringResource(id = R.string.settings_storage_image_cache_description),
                        sizeText = formatStorageBytes(state.imageCacheBytes),
                        actionText = stringResource(id = R.string.settings_storage_action_clear),
                        enabled = !state.isClearingStorage,
                        onAction = { state.clearImageCache() },
                    )
                    CouiSettingsDivider()
                    StorageStatRow(
                        dotColor = Color(0xFF9B51E0),
                        title = stringResource(id = R.string.settings_storage_browsing_history),
                        summary = stringResource(id = R.string.settings_storage_browsing_history_description),
                        sizeText = formatStorageBytes(historyBytes),
                        actionText = stringResource(id = R.string.settings_storage_action_clear),
                        enabled = !state.isClearingStorage,
                        onAction = { state.clearHistory() },
                    )
                    CouiSettingsDivider()
                    StorageStatRow(
                        dotColor = Color(0xFFF2994A),
                        title = stringResource(id = R.string.settings_storage_attachments),
                        summary =
                            stringResource(
                                id = R.string.settings_storage_attachments_description,
                                state.attachmentsCount,
                            ),
                        sizeText = formatStorageBytes(state.attachmentsBytes),
                        actionText = stringResource(id = R.string.settings_storage_action_manage),
                        enabled = !state.isClearingStorage,
                        onAction = {
                            state.clearAttachments()
                            Toast
                                .makeText(
                                    context,
                                    if (state.attachmentsCount == 0) "暂无已下载附件" else "已清理已下载附件",
                                    Toast.LENGTH_SHORT,
                                ).show()
                        },
                    )
                    CouiSettingsDivider()
                    CouiSettingsRawItem(
                        title = {
                            Text(
                                text = stringResource(id = R.string.settings_storage_limit),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        icon = {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.Database,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${storageLimitMb} MB",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(
                                    modifier = Modifier.padding(start = 4.dp),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.ChevronUp,
                                        contentDescription = null,
                                        modifier =
                                            Modifier
                                                .size(14.dp)
                                                .clickable {
                                                    storageLimitMb = (storageLimitMb + 50L).coerceAtMost(5120L)
                                                    prefs.edit().putLong("limit_mb", storageLimitMb).apply()
                                                },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.ChevronDown,
                                        contentDescription = null,
                                        modifier =
                                            Modifier
                                                .size(14.dp)
                                                .clickable {
                                                    storageLimitMb = (storageLimitMb - 50L).coerceAtLeast(50L)
                                                    prefs.edit().putLong("limit_mb", storageLimitMb).apply()
                                                },
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                    )
                }

                CouiSettingsGroup {
                    CouiSettingsRawItem(
                        title = { Text(stringResource(id = R.string.settings_storage_export_data)) },
                        summary = { Text(stringResource(id = R.string.settings_storage_export_data_description_v2)) },
                        onClick = { exportLauncher.launch("flare_data_export.json") },
                        icon = {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.ShareNodes,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
                        summary = { Text(stringResource(id = R.string.settings_storage_import_data_description_v2)) },
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        icon = {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.FileImport,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
                        onClick = exportDiagnostics,
                        icon = {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.FileLines,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stringResource(id = R.string.settings_storage_export_diagnostics_to_cache),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(
                                    modifier = Modifier.padding(start = 4.dp),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.ChevronUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FAIcon(
                                        imageVector = FontAwesomeIcons.Solid.ChevronDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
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
private fun StorageStatRow(
    dotColor: Color,
    title: String,
    summary: String,
    sizeText: String,
    actionText: String,
    enabled: Boolean,
    onAction: () -> Unit,
) {
    CouiSettingsRawItem(
        title = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        summary = { Text(text = summary) },
        onClick = onAction,
        enabled = enabled,
        icon = {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier =
                        Modifier
                            .size(10.dp)
                            .background(dotColor, CircleShape),
                )
            }
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = sizeText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.bodyMedium,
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
    historyBytes: Long,
    attachmentBytes: Long,
    totalLimitBytes: Long,
    modifier: Modifier = Modifier,
) {
    val usedBytes = postBytes + imageBytes + historyBytes + attachmentBytes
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
                historyBytes to Color(0xFF9B51E0),
                attachmentBytes to Color(0xFFF2994A),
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

private fun formatStorageBytes(bytes: Long): String =
    when {
        bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> "${bytes / 1024L} KB"
        else -> "$bytes B"
    }

@Composable
private fun storagePresenter(context: Context) =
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
        var attachmentsCountState by remember { mutableIntStateOf(0) }
        var attachmentsBytesState by remember { mutableLongStateOf(0L) }
        var refreshTick by remember { mutableIntStateOf(0) }
        val attachmentsDir = remember { File(context.filesDir, "attachments") }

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
                val (count, size) =
                    withContext(Dispatchers.IO) {
                        if (!attachmentsDir.exists()) {
                            0 to 0L
                        } else {
                            val files = attachmentsDir.walkTopDown().filter { it.isFile }.toList()
                            files.size to files.sumOf { it.length() }
                        }
                    }
                cacheSizeBytesState = newCacheSize
                imageCacheBytesState = diskSize + mediaSize
                attachmentsCountState = count
                attachmentsBytesState = size
            }
        }

        fun clearPostCacheAction() {
            if (isClearingStorageState) return
            scope.launch {
                isClearingStorageState = true
                try {
                    presenter.clearCacheSuspend()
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

        fun clearAttachmentsAction() {
            if (isClearingStorageState) return
            scope.launch {
                withContext(Dispatchers.IO) {
                    attachmentsDir.deleteRecursively()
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
            val attachmentsCount: Int = attachmentsCountState
            val attachmentsBytes: Long = attachmentsBytesState
            val isClearingStorage: Boolean = isClearingStorageState

            fun clearPostCache() = clearPostCacheAction()
            fun clearImageCache() = clearImageCacheAction()
            fun clearAllCache() = clearAllCacheAction()
            fun clearAttachments() = clearAttachmentsAction()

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
