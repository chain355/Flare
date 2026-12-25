package dev.dimension.flare.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import dev.dimension.flare.ui.component.CouiAlertDialog as AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.couiMenuAnchor
import com.itos.coui.menu.rememberCouiMenuAnchor
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.EllipsisVertical
import compose.icons.fontawesomeicons.solid.Pen
import compose.icons.fontawesomeicons.solid.Plus
import compose.icons.fontawesomeicons.solid.Trash
import dev.dimension.flare.R
import dev.dimension.flare.data.model.ProxyMode
import dev.dimension.flare.data.model.ProxyPolicy
import dev.dimension.flare.data.model.ProxyProfile
import dev.dimension.flare.data.model.ProxyProtocol
import dev.dimension.flare.data.model.ProxySettings
import dev.dimension.flare.data.model.ProxySettingsError
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareLargeFlexibleTopAppBar
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.RichText
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.isLoading
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.settings.ProxyEditorPresenter
import dev.dimension.flare.ui.presenter.settings.ProxyEditorState
import dev.dimension.flare.ui.presenter.settings.ProxySettingsPresenter
import dev.dimension.flare.ui.presenter.settings.ProxySettingsState
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import dev.dimension.flare.ui.theme.segmentedShapes2
import dev.dimension.flare.ui.theme.single
import kotlin.uuid.Uuid

@Composable
internal fun ProxySettingsScreen(onBack: () -> Unit) {
    val state = remember { ProxySettingsPresenter() }.invoke()
    ProxySettingsContent(state, onBack, rememberProxyPermission())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProxySettingsContent(
    state: ProxySettingsState,
    onBack: () -> Unit,
    beforeConnect: (() -> Unit) -> Unit,
    editorState: @Composable () -> ProxyEditorState = { remember { ProxyEditorPresenter() }.invoke() },
) {
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var choosingGlobal by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val settings = state.settings.takeSuccess()
    FlareScaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            FlareLargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.proxy_title)) },
                navigationIcon = { BackButton(onBack) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(padding).padding(horizontal = screenHorizontalPadding).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (settings != null) {
                val globalTitle = stringResource(R.string.proxy_global)
                SegmentedListItem(
                    colors = settingsRowColors(),
                    checked = choosingGlobal,
                    onCheckedChange = { choosingGlobal = it },
                    enabled = state.operation?.isLoading != true,
                    shapes = ListItemDefaults.single(),
                    content = { Text(globalTitle) },
                    trailingContent = {
                        ProxyPolicyDropdown(state, null, globalTitle, choosingGlobal, { choosingGlobal = it }, beforeConnect)
                    },
                )
                Text(stringResource(R.string.proxy_profiles), style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    settings.profiles.forEachIndexed { index, profile ->
                        var showMenu by remember(profile.id) { mutableStateOf(false) }
                        val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
                        val inUse = settings.global.proxyId == profile.id || settings.accounts.values.any { it.proxyId == profile.id }
                        SegmentedListItem(
                            colors = settingsRowColors(),
                            // 第 8 项：整行记录触点，点行内任意位置都从手指位置弹菜单。
                            modifier = Modifier.couiMenuAnchor(menuAnchor),
                            onClick = { menuAnchor.open { showMenu = true } },
                            enabled = state.operation?.isLoading != true,
                            shapes = ListItemDefaults.segmentedShapes2(index, settings.profiles.size + 1),
                            content = { Text(profile.name) },
                            supportingContent = {
                                Text("${profile.protocol.name} · ${profile.host}:${profile.port}")
                            },
                            trailingContent = {
                                Box {
                                    IconButton(
                                        onClick = { menuAnchor.open { showMenu = true } },
                                        enabled = state.operation?.isLoading != true,
                                        modifier = Modifier.couiMenuAnchor(menuAnchor),
                                    ) {
                                        FAIcon(
                                            FontAwesomeIcons.Solid.EllipsisVertical,
                                            contentDescription = "${stringResource(R.string.more)}: ${profile.name}",
                                        )
                                    }
                                    // COUI 原厂菜单（图三样式）：凝光玻璃浮层 + 原厂动效。
                                    dev.dimension.flare.ui.component.CouiDropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false },
                                        anchor = menuAnchor,
                                        onItemClick = { action ->
                                            when (action) {
                                                "edit" -> editingId = profile.id
                                                "delete" -> state.remove(profile.id)
                                            }
                                        },
                                        items =
                                            listOf(
                                                dev.dimension.flare.ui.component.CouiDropdownItem(
                                                    value = "edit",
                                                    label = stringResource(R.string.proxy_edit),
                                                    icon = FontAwesomeIcons.Solid.Pen,
                                                    enabled = state.operation?.isLoading != true,
                                                ),
                                                dev.dimension.flare.ui.component.CouiDropdownItem(
                                                    value = "delete",
                                                    label = stringResource(R.string.proxy_delete),
                                                    icon = FontAwesomeIcons.Solid.Trash,
                                                    danger = true,
                                                    enabled = state.operation?.isLoading != true && !inUse,
                                                ),
                                            ),
                                    )
                                }
                            },
                        )
                    }
                    SegmentedListItem(
                        colors = settingsRowColors(),
                        onClick = { editingId = Uuid.random().toString() },
                        enabled = state.operation?.isLoading != true,
                        shapes = ListItemDefaults.segmentedShapes2(settings.profiles.size, settings.profiles.size + 1),
                        content = { Text(stringResource(R.string.proxy_add)) },
                        leadingContent = { FAIcon(FontAwesomeIcons.Solid.Plus, contentDescription = null) },
                    )
                }
                val accounts = state.accounts.filter { it.accountKey.host != "nostr" }
                if (accounts.isNotEmpty()) {
                    Text(stringResource(R.string.proxy_accounts), style = MaterialTheme.typography.titleSmall)
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        accounts.forEachIndexed { index, account ->
                            val profile = state.accountProfiles[account.accountKey]
                            var expanded by remember(account.accountKey) { mutableStateOf(false) }
                            val label = "${stringResource(R.string.proxy_title)}: ${state.accountLabel(account)}"
                            SegmentedListItem(
                                colors = settingsRowColors(),
                                checked = expanded,
                                onCheckedChange = { expanded = it },
                                enabled = state.operation?.isLoading != true,
                                shapes = ListItemDefaults.segmentedShapes2(index, accounts.size),
                                leadingContent = { AvatarComponent(data = profile?.avatar) },
                                content = {
                                    if (profile != null) RichText(profile.name, maxLines = 1) else Text(account.platformDisplayName)
                                },
                                supportingContent = {
                                    Text(
                                        profile?.handle?.display ?: account.accountKey.toString(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                trailingContent = {
                                    ProxyPolicyDropdown(state, account.accountKey, label, expanded, { expanded = it }, beforeConnect)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    if (settings != null) {
        editingId?.let { id ->
            key(id) {
                val existing = settings.profiles.firstOrNull { it.id == id }
                ProxyEditor(
                    profile = existing ?: ProxyProfile(id, "", ProxyProtocol.HTTPS, "", 443),
                    isNew = existing == null,
                    stateProvider = editorState,
                    beforeConnect = beforeConnect,
                    onClose = {
                        editingId = null
                    },
                )
            }
        }
    }
    state.error?.let { error ->
        var dismissed by remember(error) { mutableStateOf(false) }
        if (!dismissed) {
            dev.dimension.flare.ui.component.CouiConfirmDialog(
                onDismissRequest = { dismissed = true },
                title = stringResource(R.string.proxy_title),
                message = error.localizedMessage(),
                confirmText = stringResource(if (settings == null) R.string.status_loadmore_error_retry else android.R.string.ok),
                onConfirm = {
                    dismissed = true
                    if (settings == null) state.retry()
                },
            )
        }
    }
}

@Composable
private fun ProxyPolicyDropdown(
    state: ProxySettingsState,
    accountKey: MicroBlogKey?,
    label: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    beforeConnect: (() -> Unit) -> Unit,
) {
    val settings = state.settings.takeSuccess() ?: return
    val policy = settings.policy(accountKey)
    val menuAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
    Box {
        TextButton(
            onClick = { menuAnchor.open { onExpandedChange(true) } },
            enabled = state.operation?.isLoading != true,
            modifier = Modifier.widthIn(max = 160.dp).couiMenuAnchor(menuAnchor).semantics { contentDescription = label },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(policy.label(settings), maxLines = 1, overflow = TextOverflow.Ellipsis)
                FAIcon(
                    imageVector = dev.dimension.flare.ui.component.CouiSelectArrowIcon,
                    contentDescription = null,
                    modifier = Modifier.size(width = 11.dp, height = 19.dp),
                )
            }
        }
        // COUI 原厂菜单（图三样式）：单选列表，当前策略高亮。
        val options =
            listOf(ProxyPolicy(if (accountKey == null) ProxyMode.SYSTEM else ProxyMode.INHERIT), ProxyPolicy(ProxyMode.DIRECT)) +
                settings.profiles.map { ProxyPolicy(ProxyMode.PROXY, it.id) }
        dev.dimension.flare.ui.component.CouiDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            anchor = menuAnchor,
            items =
                options.map { option ->
                    dev.dimension.flare.ui.component.CouiDropdownItem(
                        value = option,
                        label = option.label(settings),
                        selected = policy == option,
                        enabled = state.operation?.isLoading != true,
                    )
                },
            onItemClick = { option ->
                onExpandedChange(false)
                val effective = if (option.mode == ProxyMode.INHERIT) settings.global else option
                if (effective.mode == ProxyMode.PROXY) {
                    beforeConnect { state.select(accountKey, option) }
                } else {
                    state.select(accountKey, option)
                }
            },
        )
    }
}

@Composable
private fun ProxyPolicy.label(settings: ProxySettings): String =
    when (mode) {
        ProxyMode.SYSTEM -> stringResource(R.string.proxy_system)
        ProxyMode.DIRECT -> stringResource(R.string.proxy_direct)
        ProxyMode.INHERIT -> stringResource(R.string.proxy_inherit)
        ProxyMode.PROXY -> settings.profiles.firstOrNull { it.id == proxyId }?.name ?: proxyId.orEmpty()
    }

@Composable
private fun ProxyFootnote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProxyEditor(
    profile: ProxyProfile,
    isNew: Boolean,
    stateProvider: @Composable () -> ProxyEditorState,
    beforeConnect: (() -> Unit) -> Unit,
    onClose: () -> Unit,
) {
    val state = stateProvider()
    val isLoading = state.saveState is UiState.Loading || state.testState is UiState.Loading
    val name = rememberTextFieldState(profile.name)
    val host = rememberTextFieldState(profile.host)
    val port = rememberTextFieldState(profile.port.toString())
    var protocol by rememberSaveable { mutableStateOf(profile.protocol) }
    var expanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.saveState) {
        if (state.saveState is UiState.Success) onClose()
    }

    fun value() =
        profile.copy(
            name = name.text.toString().trim(),
            protocol = protocol,
            host = host.text.toString().trim(),
            port =
                port.text.toString().toIntOrNull() ?: 0,
        )
    dev.dimension.flare.ui.component.CouiContentDialog(
        onDismissRequest = { if (!isLoading) onClose() },
        title = stringResource(if (isNew) R.string.proxy_add else R.string.proxy_edit),
        confirmText = stringResource(R.string.proxy_save),
        confirmEnabled = !isLoading,
        onConfirm = { state.save(value()) },
        dismissText = stringResource(R.string.proxy_cancel),
        onDismiss = { if (!isLoading) onClose() },
        content = {
            // 弹窗内容槽自身可滚动，内层不再套 verticalScroll（否则无界高度崩溃）。
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                dev.dimension.flare.ui.component.CouiInputField(name, Modifier.fillMaxWidth(), enabled = !isLoading, label = {
                    Text(stringResource(R.string.proxy_name))
                })
                // 协议选择：COUI 原厂单选菜单（替代 Material ExposedDropdownMenuBox）。
                val protocolAnchor = com.itos.coui.menu.rememberCouiMenuAnchor()
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .clickable(enabled = !isLoading) { protocolAnchor.open { expanded = true } }
                            .couiMenuAnchor(protocolAnchor)
                            .padding(horizontal = 4.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.proxy_protocol),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Box(Modifier.weight(1f))
                    Text(
                        protocol.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color =
                            if (isLoading) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                    )
                    dev.dimension.flare.ui.component.FAIcon(
                        imageVector = dev.dimension.flare.ui.component.CouiSelectArrowIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp).size(width = 12.dp, height = 20.dp),
                    )
                }
                dev.dimension.flare.ui.component.CouiDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    anchor = protocolAnchor,
                    items =
                        ProxyProtocol.entries.map { option ->
                            dev.dimension.flare.ui.component.CouiDropdownItem(
                                value = option,
                                label = option.name,
                                selected = option == protocol,
                                enabled = !isLoading,
                            )
                        },
                    onItemClick = { option ->
                        protocol = option
                        expanded = false
                    },
                )
                dev.dimension.flare.ui.component.CouiInputField(
                    host,
                    Modifier.fillMaxWidth(),
                    enabled = !isLoading,
                    label = {
                        Text(stringResource(R.string.proxy_host))
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            autoCorrectEnabled = false,
                        ),
                )
                dev.dimension.flare.ui.component.CouiInputField(port, Modifier.fillMaxWidth(), enabled = !isLoading, label = {
                    Text(stringResource(R.string.proxy_port))
                }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                ProxyFootnote(stringResource(R.string.proxy_no_auth))
                TextButton(
                    onClick = { beforeConnect { state.test(value()) } },
                    enabled = !isLoading,
                ) { Text(stringResource(R.string.proxy_test)) }
                ProxyFootnote(stringResource(R.string.proxy_test_hint))
                if (isLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (state.isTested(value())) Text(stringResource(R.string.proxy_test_success))
                state.error?.let { Text(it.localizedMessage(), color = MaterialTheme.colorScheme.error) }
            }
        },
    )
}

@Composable
private fun rememberProxyPermission(): (() -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts
                .RequestPermission(),
        ) { granted ->
            if (granted) {
                pending?.invoke()
            } else {
                android.widget.Toast
                    .makeText(context, R.string.proxy_local_network_permission, android.widget.Toast.LENGTH_LONG)
                    .show()
            }
            pending = null
        }
    return { action ->
        val permission = "android.permission.ACCESS_LOCAL_NETWORK"
        if (android.os.Build.VERSION.SDK_INT < 37 ||
            androidx.core.content.ContextCompat
                .checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            action()
        } else {
            pending = action
            launcher.launch(permission)
        }
    }
}

@Composable
private fun ProxySettingsError.localizedMessage(): String =
    stringResource(
        when (this) {
            ProxySettingsError.NAME_REQUIRED -> R.string.proxy_error_name
            ProxySettingsError.INVALID_HOST -> R.string.proxy_error_host
            ProxySettingsError.INVALID_PORT -> R.string.proxy_error_port
            ProxySettingsError.IN_USE -> R.string.proxy_error_in_use
            ProxySettingsError.INVALID_POLICY -> R.string.proxy_error_policy
            ProxySettingsError.REQUEST_FAILED -> R.string.proxy_error_request
        },
    )
