package dev.dimension.flare.ui.screen.compose

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.verticalScroll
import dev.dimension.flare.ui.component.CouiAlertDialog as AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import dev.dimension.flare.ui.component.FlareCheckbox as Checkbox
import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import dev.dimension.flare.ui.component.FlareRadioButton as RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.FaceSmile
import compose.icons.fontawesomeicons.solid.Image
import compose.icons.fontawesomeicons.solid.PaperPlane
import compose.icons.fontawesomeicons.solid.Plus
import compose.icons.fontawesomeicons.solid.SquarePollHorizontal
import compose.icons.fontawesomeicons.solid.TriangleExclamation
import compose.icons.fontawesomeicons.solid.Xmark
import dev.dimension.flare.R
import dev.dimension.flare.common.FileItem
import dev.dimension.flare.common.InAppNotification
import dev.dimension.flare.common.Message
import dev.dimension.flare.data.datasource.microblog.ComposeConfig
import dev.dimension.flare.data.datasource.microblog.ComposeData
import dev.dimension.flare.data.model.PostActionStyle
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.ComposeReplyRestrictionMenu
import dev.dimension.flare.ui.component.EmojiPicker
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareTopAppBar
import dev.dimension.flare.ui.component.LocalTimelineAppearance
import dev.dimension.flare.ui.component.NetworkImage
import dev.dimension.flare.ui.component.TabIcon
import dev.dimension.flare.ui.component.status.CommonStatusComponent
import dev.dimension.flare.ui.component.status.LocalStatusBackgroundColor
import dev.dimension.flare.ui.component.status.StatusComponentDefaults
import dev.dimension.flare.ui.component.status.StatusVisibilityComponent
import dev.dimension.flare.ui.component.toImageVector
import dev.dimension.flare.ui.model.UiEmoji
import dev.dimension.flare.ui.model.UiProfile
import dev.dimension.flare.ui.model.UiState
import dev.dimension.flare.ui.model.UiTimelineV2
import dev.dimension.flare.ui.model.contentPostOrNull
import dev.dimension.flare.ui.model.map
import dev.dimension.flare.ui.model.mapNotNull
import dev.dimension.flare.ui.model.onError
import dev.dimension.flare.ui.model.onSuccess
import dev.dimension.flare.ui.model.takeSuccess
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.presenter.compose.ComposePresenter
import dev.dimension.flare.ui.presenter.compose.ComposeStatus
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.FlareTheme
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import moe.tlaster.precompose.molecule.producePresenter
import org.koin.compose.koinInject
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@Composable
fun ShortcutComposeRoute(
    onBack: () -> Unit,
    initialText: String = "",
    initialCursorPosition: Int = initialText.length,
    initialMedias: ImmutableList<Uri> = persistentListOf(),
) {
    FlareTheme {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        ) {
            ComposeScreen(
                onBack = onBack,
                accountType = null,
                initialText = initialText,
                initialCursorPosition = initialCursorPosition,
                initialMedias = initialMedias,
            )
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)
@Composable
internal fun ComposeScreen(
    onBack: () -> Unit,
    accountType: AccountType?,
    modifier: Modifier = Modifier,
    status: ComposeStatus? = null,
    draftGroupId: String? = null,
    initialText: String = "",
    initialCursorPosition: Int = initialText.length,
    initialMedias: ImmutableList<Uri> = persistentListOf(),
    onOpenDraftBox: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val editAltTextLabel = stringResource(R.string.compose_edit_alt_text)
    val state by producePresenter(key = "compose") {
        composePresenter(
            context = context,
            accountType = accountType,
            status = status,
            draftGroupId = draftGroupId,
            initialText = initialText,
            initialCursorPosition = initialCursorPosition,
            initialMedias = initialMedias,
        )
    }
    var showCloseConfirmDialog by remember { mutableStateOf(false) }
    val photoPickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenMultipleDocuments(),
            onResult = { uris ->
                state.mediaState.onSuccess {
                    it.addMedia(uris)
                }
            },
        )
    val focusRequester = remember { FocusRequester() }
    val contentWarningFocusRequester = remember { FocusRequester() }
    state.contentWarningState
        .onSuccess {
            LaunchedEffect(it.enabled) {
                if (it.enabled) {
                    contentWarningFocusRequester.requestFocus()
                } else {
                    focusRequester.requestFocus()
                }
            }
        }.onError {
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
        }
    BackHandler(state.hasTextContent) {
        showCloseConfirmDialog = true
    }
    Column(
        modifier =
            modifier
                .background(
                    // COUI 半屏 sheet（凝光模糊材质）场景下保持透明：此前的不透明底色
                    // 会把库 sheet 的背景模糊盖住，撰写弹窗看起来「没有模糊」。
                    // 非 COUI 回退路径（ModalBottomSheet）仍用实色底。
                    if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
                        android.os.Build.VERSION.SDK_INT >= 34
                    ) {
                        Color.Transparent
                    } else {
                        MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                    },
                    shape = MaterialTheme.shapes.large,
                ).clip(MaterialTheme.shapes.large),
    ) {
        FlareTopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            // COUI sheet 内不渲染顶栏自身的渐变模糊背景：sheet 表面已是 Kawase 模糊材质，
            // 顶栏渐变模糊叠加其上会形成「顶部一条渐变模糊带」（第 4 项），与下半部统一。
            plainSurface = dev.dimension.flare.ui.component.CouiRuntime.enabled,
            title = {
                when (state.state.composeStatus) {
                    is ComposeStatus.VVOComment -> {
                        Text(text = stringResource(id = R.string.compose_vvo_comment_title))
                    }

                    is ComposeStatus.Quote -> {
                        Text(text = stringResource(id = R.string.compose_quote_title))
                    }

                    is ComposeStatus.Reply -> {
                        Text(text = stringResource(id = R.string.compose_reply_title))
                    }

                    null -> {
                        Text(text = stringResource(id = R.string.compose_title))
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (state.hasTextContent) {
                            showCloseConfirmDialog = true
                        } else {
                            onBack()
                        }
                    },
                ) {
                    FAIcon(
                        imageVector = FontAwesomeIcons.Solid.Xmark,
                        contentDescription = stringResource(id = R.string.navigate_back),
                    )
                }
            },
            actions = {
                if (onOpenDraftBox != null && state.state.showDraft) {
                    TextButton(
                        onClick = onOpenDraftBox,
                    ) {
                        Text(text = stringResource(id = R.string.draft_box_title))
                    }
                }
                IconButton(
                    onClick = {
                        state.send {
                            onBack.invoke()
                        }
                    },
                    enabled = state.canSend,
                ) {
                    FAIcon(
                        imageVector = FontAwesomeIcons.Solid.PaperPlane,
                        contentDescription = stringResource(id = R.string.compose_send),
                    )
                }
            },
        )
        if (showCloseConfirmDialog) {
            dev.dimension.flare.ui.component.CouiConfirmDialog(
                onDismissRequest = {
                    showCloseConfirmDialog = false
                },
                title = stringResource(id = R.string.compose_close_confirm_title),
                message = stringResource(id = R.string.compose_close_confirm_message),
                confirmText = stringResource(id = R.string.compose_save_draft),
                onConfirm = {
                    state.saveDraft { dispatched ->
                        if (dispatched) {
                            showCloseConfirmDialog = false
                            onBack()
                        }
                    }
                },
                dismissText = stringResource(android.R.string.cancel),
                onDismiss = {
                    showCloseConfirmDialog = false
                    onBack()
                },
            )
        }
        Column(
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier =
                    Modifier
                        .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                state.state.selectedUsers.onSuccess { selectedUsers ->
                    state.state.accountUsers.onSuccess { accountUsers ->
                        val selectedProfiles = selectedUsers.mapNotNull { it.takeSuccess() }
                        val accounts = accountUsers.mapNotNull { it.takeSuccess() }
                        if (accounts.isNotEmpty()) {
                            val accountSelectorDescription =
                                if (selectedProfiles.isEmpty()) {
                                    stringResource(R.string.compose_select_accounts)
                                } else {
                                    stringResource(
                                        R.string.compose_select_accounts_current,
                                        selectedProfiles.joinToString { it.handle.display },
                                    )
                                }
                            Box {
                                Surface(
                                    onClick = {
                                        state.setShowAccountSelectMenu(true)
                                    },
                                    modifier =
                                        Modifier.semantics {
                                            contentDescription = accountSelectorDescription
                                        },
                                    shape = RoundedCornerShape(100),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    ComposeAccountSelector(
                                        selectedProfiles = selectedProfiles,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    )
                                }
                                dev.dimension.flare.ui.component.CouiDropdownMenu(
                                    expanded = state.showAccountSelectMenu,
                                    onDismissRequest = {
                                        state.setShowAccountSelectMenu(false)
                                    },
                                    properties = PopupProperties(focusable = false),
                                    items =
                                        accounts.map { user ->
                                            dev.dimension.flare.ui.component.CouiDropdownItem(
                                                value = user.key,
                                                label = "${user.handle.display} · ${user.key.host}",
                                                checked = selectedProfiles.any { it.key == user.key },
                                            )
                                        },
                                    onItemClick = { key ->
                                        state.state.selectAccount(key)
                                    },
                                )
                            }
                        }
                    }
                }
            }
            state.contentWarningState.onSuccess {
                AnimatedVisibility(it.enabled) {
                    Column(
                        modifier = Modifier.padding(horizontal = screenHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        dev.dimension.flare.ui.component.CouiInputField(
                            state = it.textFieldState,
                            keyboardOptions = composeKeyboardOptions,
                            singleLine = true,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .focusRequester(
                                        focusRequester = contentWarningFocusRequester,
                                    ),
                            placeholder = {
                                Text(text = stringResource(id = R.string.compose_content_warning_hint))
                            },
                        )
                        HorizontalDivider()
                    }
                }
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        // 正文输入区与屏幕边缘保持一致距离（screenHorizontalPadding），
                        // 与首页左上角头像的顶栏边距观感统一。
                        .padding(horizontal = screenHorizontalPadding),
            ) {
                dev.dimension.flare.ui.component.CouiInputField(
                    state = state.textFieldState,
                    keyboardOptions = composeKeyboardOptions,
                    singleLine = false,
                    // 第 2 项：正文输入框撑满，左右只留外层 16dp，内部不再二次缩进。
                    textHorizontalPadding = 0.dp,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .focusRequester(
                                focusRequester = focusRequester,
                            ),
                    placeholder = {
                        Text(text = stringResource(id = R.string.compose_hint))
                    },
                )

            }
            state.mediaState.onSuccess { mediaState ->
                AnimatedVisibility(mediaState.medias.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .padding(horizontal = screenHorizontalPadding)
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .contentReceiver(state.attachmentReceiver),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            mediaState.medias.forEach { media ->
                                val mediaDescription =
                                    media.textState.text
                                        .toString()
                                        .takeIf { it.isNotBlank() }
                                        ?: stringResource(
                                            id =
                                                if (media.isVideo) {
                                                    R.string.compose_video_no_alt
                                                } else {
                                                    R.string.compose_image_no_alt
                                                },
                                        )
                                Box {
                                    NetworkImage(
                                        model = media.url.toUiImage(),
                                        contentDescription = mediaDescription,
                                        modifier =
                                            Modifier
                                                .size(128.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Row(
                                        modifier =
                                            Modifier
                                                .matchParentSize(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        if (mediaState.enableAltText) {
                                            Box {
                                                var showEditDialog by remember {
                                                    mutableStateOf(false)
                                                }
                                                TextButton(
                                                    onClick = {
                                                        showEditDialog = true
                                                    },
                                                    modifier =
                                                        Modifier.semantics {
                                                            contentDescription = editAltTextLabel
                                                        },
                                                    colors =
                                                        ButtonDefaults.textButtonColors(
                                                            containerColor = Color.Black.copy(alpha = 0.8f),
                                                            contentColor = Color.White,
                                                        ),
                                                ) {
                                                    Text("ALT")
                                                }
                                                if (showEditDialog) {
                                                    dev.dimension.flare.ui.component.CouiContentDialog(
                                                        onDismissRequest = {
                                                            showEditDialog = false
                                                        },
                                                        title = stringResource(id = R.string.media_alt_text),
                                                        confirmText = stringResource(android.R.string.ok),
                                                        onConfirm = {
                                                            showEditDialog = false
                                                        },
                                                        content = {
                                                            NetworkImage(
                                                                model = media.url.toUiImage(),
                                                                contentDescription = mediaDescription,
                                                                modifier =
                                                                    Modifier
                                                                        .size(128.dp)
                                                                        .clip(RoundedCornerShape(8.dp)),
                                                            )
                                                            dev.dimension.flare.ui.component.CouiInputField(
                                                                media.textState,
                                                                keyboardOptions = composeKeyboardOptions,
                                                                trailingIcon = {
                                                                    val remainingLength =
                                                                        mediaState.altTextMaxLength - media.textState.text.length
                                                                    Text(
                                                                        remainingLength.toString(),
                                                                        color =
                                                                            if (remainingLength > 10) {
                                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                                            } else {
                                                                                MaterialTheme.colorScheme.error
                                                                            },
                                                                    )
                                                                },
                                                                modifier = Modifier.padding(top = 12.dp),
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                mediaState.removeMedia(media.uri)
                                            },
                                            colors =
                                                IconButtonDefaults.iconButtonColors(
                                                    containerColor = Color.Black.copy(alpha = 0.8f),
                                                    contentColor = Color.White,
                                                ),
                                        ) {
                                            FAIcon(
                                                imageVector = FontAwesomeIcons.Solid.Xmark,
                                                contentDescription = stringResource(id = R.string.compose_remove_media),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (mediaState.canSensitive) {
                            val sensitiveInteractionSource = remember { MutableInteractionSource() }
                            Row(
                                modifier =
                                    Modifier
                                        .padding(horizontal = screenHorizontalPadding)
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = sensitiveInteractionSource,
                                            indication = null,
                                        ) {
                                            mediaState.setMediaSensitive(!mediaState.isMediaSensitive)
                                        },
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = mediaState.isMediaSensitive,
                                    onCheckedChange = { mediaState.setMediaSensitive(it) },
                                    interactionSource = sensitiveInteractionSource,
                                )
                                Text(text = stringResource(id = R.string.compose_media_sensitive))
                            }
                        }
                    }
                }
            }
            state.pollState.let { pollState ->
                AnimatedVisibility(pollState.enabled) {
                    Column(
                        modifier =
                            Modifier
                                .padding(horizontal = screenHorizontalPadding)
                                .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val items =
                                if (pollState.allowsMultiple) {
                                    mapOf(
                                        true to stringResource(id = R.string.compose_poll_single_choice),
                                        false to stringResource(id = R.string.compose_poll_multiple_choice),
                                    )
                                } else {
                                    emptyMap()
                                }
                            Row(
                                modifier =
                                    Modifier
                                        .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items.forEach { (singleChoice, label) ->
                                    FilterChip(
                                        selected = pollState.pollSingleChoice == singleChoice,
                                        onClick = {
                                            pollState.setPollSingleChoice(singleChoice)
                                        },
                                        label = {
                                            Text(label)
                                        },
                                    )
                                }
                            }
                            FilledTonalIconButton(
                                onClick = {
                                    pollState.addPollOption()
                                },
                                enabled = pollState.canAddPollOption,
                            ) {
                                FAIcon(
                                    imageVector = FontAwesomeIcons.Solid.Plus,
                                    contentDescription = stringResource(id = R.string.compose_add_poll_option),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        if (!pollState.isSupported) {
                            Text(
                                text = stringResource(R.string.compose_poll_unsupported_accounts),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        pollState.maxOptionLength?.let { limit ->
                            Text(
                                text = stringResource(R.string.compose_poll_option_limits, pollState.maxOptions, limit),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        pollState.options.forEachIndexed { index, textFieldState ->
                            PollOption(
                                textFieldState = textFieldState,
                                index = index,
                                onRemove = {
                                    pollState.removePollOption(index)
                                },
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                pollState.setShowExpirationMenu(true)
                            },
                            modifier =
                                Modifier
                                    .align(Alignment.End),
                        ) {
                            Text(
                                text =
                                    stringResource(
                                        id = R.string.compose_poll_expiration_at,
                                        stringResource(id = pollState.expiredAt.textId),
                                    ),
                            )
                            dev.dimension.flare.ui.component.CouiDropdownMenu(
                                expanded = pollState.showExpirationMenu,
                                onDismissRequest = {
                                    pollState.setShowExpirationMenu(false)
                                },
                                properties = PopupProperties(focusable = false),
                                items =
                                    PollExpiration.entries.map { expiration ->
                                        dev.dimension.flare.ui.component.CouiDropdownItem(
                                            value = expiration,
                                            label = stringResource(id = expiration.textId),
                                        )
                                    },
                                onItemClick = { expiration ->
                                    pollState.setExpiredAt(expiration)
                                    pollState.setShowExpirationMenu(false)
                                },
                            )
                        }
                    }
                }
            }

            state.state.replyState?.let { replyState ->
                replyState.onSuccess { state ->
                    val content = state.contentPostOrNull()
                    if (content != null) {
                        val quoteCardColor =
                            if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
                                android.os.Build.VERSION.SDK_INT >= 34
                            ) {
                                // COUI 半透明模糊面板内使用半透明卡片，避免实色卡片遮住面板材质。
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
                            } else {
                                CardDefaults.cardColors().containerColor
                            }
                        Card(
                            modifier = Modifier.padding(horizontal = screenHorizontalPadding),
                            colors = CardDefaults.cardColors(containerColor = quoteCardColor),
                        ) {
                            CompositionLocalProvider(
                                LocalStatusBackgroundColor provides quoteCardColor,
                                LocalTimelineAppearance provides
                                    LocalTimelineAppearance.current.copy(
                                        showMedia = false,
                                        expandMediaSize = false,
                                        showLinkPreview = false,
                                        postActionStyle = PostActionStyle.Hidden,
                                    ),
                            ) {
                                CommonStatusComponent(
                                    item = content,
                                    modifier =
                                        Modifier
                                            .padding(StatusComponentDefaults.quotePadding)
                                            .fillMaxWidth(),
                                    isQuote = true,
                                    isClickable = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            modifier =
                Modifier
                    .heightIn(min = 16.dp)
                    .fillMaxWidth(),
            // COUI 凝光 sheet 场景下工具栏必须透明，让上半部分（sheet 整体）的模糊背景
            // 连续透出；此前 tonalElevation=8.dp 的不透明底把图片/回复选项这一栏割裂成实色。
            color =
                if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
                    android.os.Build.VERSION.SDK_INT >= 34
                ) {
                    Color.Transparent
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            tonalElevation = if (dev.dimension.flare.ui.component.CouiRuntime.enabled) 0.dp else 8.dp,
        ) {
            Row(
                modifier = Modifier.padding(start = 4.dp),
            ) {
                state.mediaState.onSuccess {
                    if (it.enabled) {
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    arrayOf(
                                        "image/*",
                                        "video/*",
                                    ),
                                )
                            },
                            enabled = state.canMedia,
                        ) {
                            FAIcon(
                                imageVector = FontAwesomeIcons.Solid.Image,
                                contentDescription = stringResource(id = R.string.compose_add_media),
                            )
                        }
                    }
                }
                state.pollState.takeIf { it.isSupported || it.enabled }?.let {
                    IconButton(
                        onClick = {
                            it.togglePoll()
                        },
                        enabled = state.canPoll,
                    ) {
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.SquarePollHorizontal,
                            contentDescription =
                                stringResource(
                                    id =
                                        if (it.enabled) {
                                            R.string.compose_disable_poll
                                        } else {
                                            R.string.compose_enable_poll
                                        },
                                ),
                        )
                    }
                }
                state.state.visibilityState.onSuccess { visibilityState ->
                    val visibilityName = stringResource(id = visibilityState.visibility.localName)
                    val changeVisibilityLabel =
                        stringResource(R.string.compose_change_visibility, visibilityName)
                    IconButton(
                        onClick = {
                            visibilityState.showVisibilityMenu()
                        },
                    ) {
                        StatusVisibilityComponent(
                            visibility = visibilityState.visibility,
                            modifier =
                                Modifier.semantics {
                                    contentDescription = changeVisibilityLabel
                                },
                        )
                        dev.dimension.flare.ui.component.CouiDropdownMenu(
                            expanded = visibilityState.showVisibilityMenu,
                            onDismissRequest = {
                                visibilityState.hideVisibilityMenu()
                            },
                            properties = PopupProperties(focusable = false),
                            items =
                                visibilityState.allVisibilities.map { visibility ->
                                    dev.dimension.flare.ui.component.CouiDropdownItem(
                                        value = visibility,
                                        label = stringResource(id = visibility.localName),
                                        selected = visibility == visibilityState.visibility,
                                    )
                                },
                            onItemClick = { visibility ->
                                visibilityState.setVisibility(visibility)
                                visibilityState.hideVisibilityMenu()
                            },
                        )
                    }
                }
                state.state.replyRestriction?.let { restriction ->
                    ComposeReplyRestrictionMenu(
                        restriction = restriction,
                        onSelect = state.state::setReplyRestriction,
                    )
                }
                state.contentWarningState.onSuccess {
                    IconButton(
                        onClick = {
                            it.toggle()
                        },
                    ) {
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.TriangleExclamation,
                            contentDescription =
                                stringResource(
                                    id =
                                        if (it.enabled) {
                                            R.string.compose_disable_content_warning
                                        } else {
                                            R.string.compose_enable_content_warning
                                        },
                                ),
                        )
                    }
                }
                state.state.emojiState.onSuccess { emojis ->
                    AnimatedVisibility(emojis.size > 0) {
                        IconButton(
                            onClick = {
                                state.setShowEmojiMenu(!state.showEmojiMenu)
                            },
                        ) {
                            FAIcon(
                                imageVector = FontAwesomeIcons.Solid.FaceSmile,
                                contentDescription =
                                    stringResource(
                                        id =
                                            if (state.showEmojiMenu) {
                                                R.string.compose_hide_emoji_picker
                                            } else {
                                                R.string.compose_show_emoji_picker
                                            },
                                    ),
                            )
                            if (state.showEmojiMenu) {
                                Popup(
                                    alignment = Alignment.BottomStart,
                                    onDismissRequest = {
                                        state.setShowEmojiMenu(false)
                                    },
                                    offset =
                                        IntOffset(
                                            x = 0,
                                            y =
                                                with(LocalDensity.current) {
                                                    -48.dp.roundToPx()
                                                },
                                        ),
                                    properties =
                                        PopupProperties(
                                            usePlatformDefaultWidth = true,
                                            focusable = true,
                                        ),
                                ) {
                                    Card(
                                        modifier =
                                            Modifier
                                                .sizeIn(
                                                    maxHeight = 256.dp,
                                                    maxWidth = 384.dp,
                                                ),
                                        colors =
                                            CardDefaults.cardColors(
                                                containerColor =
                                                    if (dev.dimension.flare.ui.component.CouiRuntime.enabled &&
                                                        android.os.Build.VERSION.SDK_INT >= 34
                                                    ) {
                                                        // 悬浮在 COUI 半透明撰写面板上时同样使用半透明底色。
                                                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f)
                                                    } else {
                                                        CardDefaults.cardColors().containerColor
                                                    },
                                            ),
                                        elevation =
                                            CardDefaults.elevatedCardElevation(
                                                defaultElevation = 3.dp,
                                            ),
                                    ) {
                                        EmojiPicker(
                                            data = emojis.data,
                                            onEmojiSelected = state::selectEmoji,
                                            accountType = emojis.accountType,
                                            modifier =
                                                Modifier
                                                    .padding(8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                state.languageState.onSuccess { languageState ->
                    Box {
                        TextButton(
                            onClick = {
                                languageState.setShowLanguagePicker(true)
                            },
                        ) {
                            Text(languageState.selectedLanguageName)
                        }
                        if (languageState.showLanguagePicker) {
                            dev.dimension.flare.ui.component.CouiContentDialog(
                                onDismissRequest = {
                                    languageState.setShowLanguagePicker(false)
                                },
                                title = stringResource(id = R.string.settings_language_title),
                                confirmText = stringResource(android.R.string.ok),
                                onConfirm = {
                                    languageState.setShowLanguagePicker(false)
                                },
                                content = {
                                    // Lazy* 在 COUI 弹窗 content 槽（verticalScroll 内无界测量）会崩溃，
                                    // 必须自带有界上界；其余内容高度交给弹窗自身（weight+scroll）。
                                    LazyColumn(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = dev.dimension.flare.ui.component.couiDialogContentMaxHeight(reserved = 260.dp)),
                                    ) {
                                        items(languageState.allLanguage) { (locale, tag) ->
                                            ListItem(
                                                modifier =
                                                    Modifier
                                                        .clickable {
                                                            languageState.selectLanguage(tag)
                                                        },
                                                trailingContent = {
                                                    if (languageState.allowMultiple) {
                                                        Checkbox(
                                                            checked =
                                                                languageState.selectedLanguage
                                                                    .contains(
                                                                        tag,
                                                                    ),
                                                            onCheckedChange = {
                                                                languageState.selectLanguage(
                                                                    tag,
                                                                )
                                                            },
                                                            enabled =
                                                                languageState.canSelect ||
                                                                    languageState.selectedLanguage.contains(
                                                                        tag,
                                                                    ),
                                                        )
                                                    } else {
                                                        RadioButton(
                                                            selected =
                                                                languageState.selectedLanguage
                                                                    .contains(
                                                                        tag,
                                                                    ),
                                                            onClick = {
                                                                languageState.selectLanguage(
                                                                    tag,
                                                                )
                                                            },
                                                        )
                                                    }
                                                },
                                                colors =
                                                    ListItemDefaults.colors(
                                                        containerColor = Color.Transparent,
                                                    ),
                                                elevation = ListItemDefaults.elevation(),
                                                content = {
                                                    Text(locale.displayName)
                                                },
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
    }
}

@Composable
private fun ComposeAccountSelector(
    selectedProfiles: List<UiProfile>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (selectedProfiles.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                selectedProfiles.forEach { user ->
                    ComposeAccountAvatar(user = user, size = 34.dp)
                }
            }
        }
        Box(
            modifier =
                Modifier
                    .size(32.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
                        CircleShape,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            FAIcon(FontAwesomeIcons.Solid.Plus, contentDescription = null)
        }
    }
}

@Composable
private fun ComposeAccountAvatar(
    user: UiProfile,
    size: Dp,
) {
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.BottomEnd,
    ) {
        AvatarComponent(user.avatar, size = size)
        Box(
            modifier =
                Modifier
                    .size(size * 0.4f)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(2.dp),
            contentAlignment = Alignment.Center,
        ) {
            TabIcon(
                icon = user.platformIcon,
                contentDescription = null,
                size = size * 0.24f,
            )
        }
    }
}

@Composable
private fun PollOption(
    textFieldState: TextFieldState,
    index: Int,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    dev.dimension.flare.ui.component.CouiInputField(
        state = textFieldState,
        keyboardOptions = composeKeyboardOptions,
        modifier =
            modifier
                .fillMaxWidth(),
        placeholder = {
            Text(text = stringResource(id = R.string.compose_poll_option_hint, index + 1))
        },
        trailingIcon = {
            IconButton(
                onClick = onRemove,
                enabled = index > 1,
            ) {
                FAIcon(
                    imageVector = FontAwesomeIcons.Solid.Xmark,
                    contentDescription =
                        stringResource(
                            id = R.string.compose_remove_poll_option,
                            index + 1,
                        ),
                )
            }
        },
    )
}

private val composeKeyboardOptions =
    KeyboardOptions(
        capitalization = KeyboardCapitalization.Sentences,
        keyboardType = KeyboardType.Text,
    )

@Composable
private fun composePresenter(
    context: Context,
    accountType: AccountType?,
    status: ComposeStatus? = null,
    draftGroupId: String? = null,
    initialText: String = "",
    initialCursorPosition: Int = initialText.length,
    initialMedias: ImmutableList<Uri> = persistentListOf(),
) = run {
    val state =
        remember(status, accountType, draftGroupId) {
            ComposePresenter(
                accountType = accountType,
                status = status,
                draftGroupId = draftGroupId,
            )
        }.invoke()
    val textFieldState by remember {
        mutableStateOf(
            TextFieldState(
                initialText = initialText,
                initialSelection = TextRange(initialCursorPosition.coerceIn(0, initialText.length)),
            ),
        )
    }

    LaunchedEffect(textFieldState.text) {
        state.setText(textFieldState.text.toString())
    }

    val remainingLength: UiState<Int> =
        state.remainingLength
            ?.let { UiState.Success(it) }
            ?: UiState.Loading()

    val pollState = pollPresenter(state.pollConfig)

    val mediaConfig by rememberUpdatedState(state.composeConfig.takeSuccess()?.media)
    val scope = rememberCoroutineScope()
    val notification = koinInject<InAppNotification>()
    val pollEnabled by rememberUpdatedState(pollState.enabled)
    val media =
        remember(context) {
            ComposeMediaState(
                context,
                { mediaConfig },
                initialMedias,
                scope,
                imagesAllowed = { !pollEnabled },
                onError = { notification.onError(Message.Compose, it) },
            )
        }
    DisposableEffect(media) { onDispose { media.close() } }
    val imageReceiver = remember(media) { ComposeImageReceiver(context, media) }
    val attachmentReceiver =
        remember(media) {
            ComposeImageReceiver(context, media) { text ->
                textFieldState.edit {
                    replace(selection.min, selection.max, text)
                }
            }
        }
    val mediaState =
        state.composeConfig
            .mapNotNull {
                it.media
            }.map {
                media
            }

    val mimeTypes = media.medias.map { item -> FileItem(context, item.uri).mimeType.orEmpty() }
    LaunchedEffect(mimeTypes) { state.setMediaMimeTypes(mimeTypes) }

    val contentWarningState =
        state.composeConfig
            .mapNotNull {
                it.contentWarning
            }.map {
                contentWarningPresenter()
            }

    val spoilerText =
        contentWarningState
            .takeSuccess()
            ?.takeIf { it.enabled }
            ?.textFieldState
            ?.text
            ?.toString()
    LaunchedEffect(spoilerText) { state.setSpoilerText(spoilerText) }

    val languageState =
        state.composeConfig
            .mapNotNull {
                it.language
            }.map {
                languageState(it)
            }
    state.initialTextState?.onSuccess {
        LaunchedEffect(it) {
            if (it.text.isNotEmpty()) {
                textFieldState.edit {
                    append(it.text)
                    selection = TextRange(it.cursorPosition)
                }
            }
        }
    }
    state.loadedDraftState?.onSuccess { draft ->
        val composeConfig = state.composeConfig.takeSuccess()
        val canApplyDraft =
            (composeConfig?.visibility == null || state.visibilityState.takeSuccess() != null) &&
                (composeConfig?.media == null || mediaState is UiState.Success) &&
                (composeConfig?.contentWarning == null || contentWarningState is UiState.Success) &&
                (composeConfig?.language == null || languageState is UiState.Success)
        LaunchedEffect(draft.groupId, draft.updatedAt, canApplyDraft) {
            if (!canApplyDraft) {
                return@LaunchedEffect
            }
            textFieldState.edit {
                delete(0, length)
                append(draft.data.content)
                selection = TextRange(length)
            }
            media.replaceMedias(draft.medias)
            media.setMediaSensitive(draft.data.sensitive)
            pollState.setPoll(draft.data.poll)
            contentWarningState.takeSuccess()?.setText(draft.data.spoilerText)
            languageState.takeSuccess()?.setSelectedLanguages(draft.data.language)
            state.consumeLoadedDraft()
        }
    }

    val canPoll = pollState.enabled || media.medias.isEmpty()
    val canMedia = media.canAddMedia && !pollEnabled
    val hasPollMediaConflict = pollState.enabled && state.pollConfig?.allowsMedia == false && media.medias.isNotEmpty()
    var showEmojiMenu by remember { mutableStateOf(false) }
    var showAccountSelectMenu by remember { mutableStateOf(false) }
    val buildComposeData by rememberUpdatedState {
        ComposeData(
            content = textFieldState.text.toString(),
            medias =
                media.medias.map {
                    ComposeData.Media(
                        file = FileItem(context, it.uri),
                        altText =
                            it.textState.text
                                .toString()
                                .takeIf { it.isNotEmpty() },
                    )
                },
            poll =
                pollState.takeIf { it.enabled }?.let {
                    ComposeData.Poll(
                        multiple = !it.pollSingleChoice,
                        expiredAfter = it.expiredAt.duration.inWholeMilliseconds,
                        options =
                            it.options.map { option ->
                                option.text.toString()
                            },
                    )
                },
            sensitive = media.isMediaSensitive,
            spoilerText = spoilerText,
            visibility = state.visibility,
            replyRestriction = state.replyRestriction,
            referenceStatus =
                state.composeStatus?.let {
                    ComposeData.ReferenceStatus(
                        composeStatus = it,
                    )
                },
            language = languageState.takeSuccess()?.selectedLanguage.orEmpty(),
        )
    }
    val currentState by rememberUpdatedState(state)
    object {
        val remainingLength =
            remainingLength.map {
                it.toString()
            }
        val textFieldState = textFieldState
        val canSend = state.canSend && pollState.canSend && !hasPollMediaConflict
        val canPoll = canPoll
        val canMedia = canMedia
        val pollState = pollState
        val mediaState = mediaState
        val imageReceiver = imageReceiver
        val attachmentReceiver = attachmentReceiver
        val contentWarningState = contentWarningState
        val state = state
        val showAccountSelectMenu = showAccountSelectMenu
        val languageState = languageState
        val hasTextContent =
            textFieldState.text.toString().isNotBlank() || media.medias.isNotEmpty() || media.hasPendingImports || pollEnabled

        fun selectEmoji(emoji: UiEmoji) {
            textFieldState.edit {
                insert(textFieldState.selection.start, emoji.insertText)
            }
        }

        val showEmojiMenu = showEmojiMenu

        fun setShowEmojiMenu(value: Boolean) {
            showEmojiMenu = value
        }

        fun setShowAccountSelectMenu(value: Boolean) {
            showAccountSelectMenu = value
        }

        fun send(onDispatched: () -> Unit = {}) {
            media.dispatchWhenReady({ callback -> currentState.send(buildComposeData(), callback) }) { dispatched ->
                if (dispatched) onDispatched()
            }
        }

        fun saveDraft(onDispatched: (Boolean) -> Unit) {
            media.dispatchWhenReady({ callback -> currentState.saveDraft(buildComposeData(), callback) }, onDispatched)
        }
    }
}

@Composable
private fun contentWarningPresenter() =
    run {
        val textFieldState by remember {
            mutableStateOf(TextFieldState(""))
        }
        var enabled by remember {
            mutableStateOf(false)
        }
        object {
            val textFieldState = textFieldState
            val enabled = enabled

            fun toggle() {
                enabled = !enabled
            }

            fun setText(value: String?) {
                enabled = !value.isNullOrEmpty()
                textFieldState.edit {
                    delete(0, length)
                    value?.let(::append)
                }
            }

            fun clear() {
                enabled = false
                textFieldState.edit {
                    delete(0, length)
                }
            }
        }
    }

@Composable
private fun pollPresenter(config: ComposeConfig.Poll?) =
    run {
        var enabled by remember {
            mutableStateOf(false)
        }
        var options by remember {
            mutableStateOf(listOf(TextFieldState(), TextFieldState()))
        }
        var pollSingleChoice by remember {
            mutableStateOf(true)
        }
        var expiredAt by remember {
            mutableStateOf(PollExpiration.Minutes5)
        }
        var showExpirationMenu by remember {
            mutableStateOf(false)
        }
        object {
            val enabled = enabled
            val options = options.toImmutableList()
            val isSupported = config != null
            val allowsMultiple = config?.allowsMultiple == true
            val maxOptions = config?.maxOptions ?: 0
            val maxOptionLength = config?.maxOptionLength
            val pollSingleChoice = config?.allowsMultiple == false || pollSingleChoice
            val canAddPollOption = options.size < maxOptions
            val canSend = !enabled || config?.canPublishOptions(options.map { it.text.toString() }) == true
            val expiredAt = expiredAt
            val showExpirationMenu = showExpirationMenu

            fun togglePoll() {
                enabled = !enabled
                if (!enabled) {
                    options = listOf(TextFieldState(), TextFieldState())
                    pollSingleChoice = true
                    expiredAt = PollExpiration.Minutes5
                }
            }

            fun addPollOption() {
                options = options + TextFieldState()
            }

            fun removePollOption(index: Int) {
                options = options.filterIndexed { i, _ -> i != index }
            }

            fun setPollSingleChoice(singleChoice: Boolean) {
                pollSingleChoice = singleChoice
            }

            fun setExpiredAt(value: PollExpiration) {
                expiredAt = value
            }

            fun setShowExpirationMenu(value: Boolean) {
                showExpirationMenu = value
            }

            fun setPoll(value: ComposeData.Poll?) {
                if (value == null) {
                    clear()
                    return
                }
                enabled = true
                options =
                    value.options
                        .ifEmpty { listOf("", "") }
                        .map(::TextFieldState)
                        .let { current ->
                            if (current.size == 1) {
                                current + TextFieldState()
                            } else {
                                current
                            }
                        }
                pollSingleChoice = !value.multiple
                expiredAt = PollExpiration.fromDuration(value.expiredAfter)
            }

            fun clear() {
                enabled = false
                options = listOf(TextFieldState(), TextFieldState())
                pollSingleChoice = true
                expiredAt = PollExpiration.Minutes5
                showExpirationMenu = false
            }
        }
    }

@Composable
private fun languageState(config: ComposeConfig.Language) =
    run {
        val allLanguage =
            remember {
                config.sortedIsoCodes
                    .map {
                        @Suppress("DEPRECATION")
                        Locale(it) to it
                    }.toImmutableList()
            }
        var selectedLanguage by remember {
            mutableStateOf(
                listOfNotNull(
                    allLanguage
                        .firstOrNull {
                            it.first.isO3Language == Locale.getDefault().isO3Language
                        }?.second,
                ).toImmutableList(),
            )
        }
        var showLanguagePicker by remember {
            mutableStateOf(false)
        }

        object {
            val allLanguage = allLanguage
            val selectedLanguage = selectedLanguage
            val allowMultiple = config.maxCount > 1
            val canSelect = selectedLanguage.size < config.maxCount

            val selectedLanguageName =
                selectedLanguage.joinToString(" ") { tag ->
                    @Suppress("DEPRECATION")
                    Locale(tag).displayName
                }
            val showLanguagePicker = showLanguagePicker

            fun setShowLanguagePicker(value: Boolean) {
                showLanguagePicker = value
            }

            fun selectLanguage(tag: String) {
                if (config.maxCount == 1) {
                    selectedLanguage = persistentListOf(tag)
                } else if (selectedLanguage.contains(tag) && selectedLanguage.size > 1) {
                    selectedLanguage = (selectedLanguage - tag).toImmutableList()
                } else if (!selectedLanguage.contains(tag) && selectedLanguage.size < config.maxCount) {
                    selectedLanguage = (selectedLanguage + tag).toImmutableList()
                }
            }

            fun setSelectedLanguages(tags: List<String>) {
                selectedLanguage =
                    tags
                        .filter { tag ->
                            allLanguage.any { it.second == tag }
                        }.take(config.maxCount)
                        .toImmutableList()
            }
        }
    }

internal enum class PollExpiration(
    val textId: Int,
    val duration: Duration,
) {
    Minutes5(R.string.compose_poll_expiration_5_minutes, 5.minutes),
    Minutes30(R.string.compose_poll_expiration_30_minutes, 30.minutes),
    Hours1(R.string.compose_poll_expiration_1_hour, 1.hours),
    Hours6(R.string.compose_poll_expiration_6_hours, 6.hours),
    Hours12(R.string.compose_poll_expiration_12_hours, 12.hours),
    Days1(R.string.compose_poll_expiration_1_day, 1.days),
    Days3(R.string.compose_poll_expiration_3_days, 3.days),
    Days7(R.string.compose_poll_expiration_7_days, 7.days),

    ;

    companion object {
        fun fromDuration(durationMillis: Long): PollExpiration =
            entries.minByOrNull { item ->
                kotlin.math.abs(item.duration.inWholeMilliseconds - durationMillis)
            } ?: Minutes5
    }
}

internal val UiTimelineV2.Post.Visibility.localName: Int
    get() =
        when (this) {
            UiTimelineV2.Post.Visibility.Public -> {
                R.string.misskey_visibility_public
            }

            UiTimelineV2.Post.Visibility.Home -> {
                R.string.misskey_visibility_home
            }

            UiTimelineV2.Post.Visibility.Followers -> {
                R.string.misskey_visibility_followers
            }

            UiTimelineV2.Post.Visibility.Specified -> {
                R.string.misskey_visibility_specified
            }

            UiTimelineV2.Post.Visibility.Friends -> {
                R.string.visibility_friends
            }

            UiTimelineV2.Post.Visibility.SelfOnly -> {
                R.string.visibility_self
            }

            UiTimelineV2.Post.Visibility.Channel -> {
                R.string.misskey_visibility_public
            }
        }

internal val UiTimelineV2.Post.Visibility.localDescription: Int
    get() =
        when (this) {
            UiTimelineV2.Post.Visibility.Public -> {
                R.string.misskey_visibility_public_description
            }

            UiTimelineV2.Post.Visibility.Home -> {
                R.string.misskey_visibility_home_description
            }

            UiTimelineV2.Post.Visibility.Followers -> {
                R.string.misskey_visibility_followers_description
            }

            UiTimelineV2.Post.Visibility.Specified -> {
                R.string.misskey_visibility_specified_description
            }

            UiTimelineV2.Post.Visibility.Friends -> {
                R.string.visibility_friends_description
            }

            UiTimelineV2.Post.Visibility.SelfOnly -> {
                R.string.visibility_self_description
            }

            UiTimelineV2.Post.Visibility.Channel -> {
                R.string.misskey_visibility_public_description
            }
        }
