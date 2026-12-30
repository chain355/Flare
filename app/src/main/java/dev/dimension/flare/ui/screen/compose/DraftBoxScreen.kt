package dev.dimension.flare.ui.screen.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import dev.dimension.flare.ui.component.FlareMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import dev.dimension.flare.ui.component.CouiIconButton as IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import compose.icons.FontAwesomeIcons
import compose.icons.fontawesomeicons.Solid
import compose.icons.fontawesomeicons.solid.ArrowsRotate
import compose.icons.fontawesomeicons.solid.BoxOpen
import compose.icons.fontawesomeicons.solid.EllipsisVertical
import compose.icons.fontawesomeicons.solid.PaperPlane
import compose.icons.fontawesomeicons.solid.Pen
import compose.icons.fontawesomeicons.solid.Trash
import compose.icons.fontawesomeicons.solid.TriangleExclamation
import compose.icons.fontawesomeicons.solid.Upload
import compose.icons.fontawesomeicons.solid.Video
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.AvatarComponent
import dev.dimension.flare.ui.component.BackButton
import dev.dimension.flare.ui.component.DateTimeText
import dev.dimension.flare.ui.component.FAIcon
import dev.dimension.flare.ui.component.FlareDropdownMenu
import dev.dimension.flare.ui.component.FlareScaffold
import dev.dimension.flare.ui.component.FlareTopAppBar
import dev.dimension.flare.ui.component.NetworkImage
import dev.dimension.flare.ui.model.UiDraft
import dev.dimension.flare.ui.model.UiDraftMediaType
import dev.dimension.flare.ui.model.UiDraftStatus
import dev.dimension.flare.ui.model.toUiImage
import dev.dimension.flare.ui.presenter.compose.DraftBoxPresenter
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.theme.screenHorizontalPadding
import dev.dimension.flare.ui.theme.segmentedShapes2
import moe.tlaster.precompose.molecule.producePresenter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DraftBoxScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
) {
    val state by producePresenter {
        remember { DraftBoxPresenter() }.invoke()
    }
    FlareScaffold(
        topBar = {
            FlareTopAppBar(
                title = {
                    Text(text = stringResource(id = R.string.draft_box_title))
                },
                navigationIcon = {
                    BackButton(onBack = onBack)
                },
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = screenHorizontalPadding)
                    .padding(bottom = 16.dp),
            contentPadding = paddingValues,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            if (state.items.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillParentMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement =
                            Arrangement.spacedBy(
                                8.dp,
                                Alignment.CenterVertically,
                            ),
                    ) {
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.BoxOpen,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(id = R.string.draft_box_empty),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                items(state.items, key = { item -> item.groupId }) { item ->
                    DraftBoxItem(
                        item = item,
                        index = state.items.indexOf(item),
                        total = state.items.size,
                        onRetry = { state.retry(item.groupId) },
                        onSend = { state.send(item.groupId) },
                        onDelete = { state.delete(item.groupId) },
                        onEdit = { onEdit(item.groupId) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DraftBoxItem(
    item: UiDraft,
    index: Int,
    total: Int,
    onRetry: () -> Unit,
    onSend: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember(item.groupId) { mutableStateOf(false) }
    SegmentedListItem(
        onClick = onEdit,
        modifier = modifier,
        shapes = ListItemDefaults.segmentedShapes2(index, total),
        enabled = item.status != UiDraftStatus.SENDING,
        leadingContent = {
            when (item.status) {
                UiDraftStatus.DRAFT -> {}

                UiDraftStatus.FAILED -> {
                    FAIcon(
                        imageVector = FontAwesomeIcons.Solid.TriangleExclamation,
                        contentDescription = stringResource(R.string.compose_notification_error),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }

                UiDraftStatus.SENDING -> {
                    FAIcon(
                        imageVector = FontAwesomeIcons.Solid.Upload,
                        contentDescription = stringResource(R.string.compose_notification_progress),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        overlineContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item.accounts.forEach { account ->
                    AvatarComponent(
                        data = account.avatar,
                        size = 22.dp,
                        contentDescription =
                            stringResource(
                                R.string.draft_box_posting_account,
                                account.account.accountKey.toString(),
                            ),
                    )
                }
            }
        },
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item.data.spoilerText
                    ?.takeIf { it.isNotBlank() }
                    ?.let { spoilerText ->
                        Text(
                            text = spoilerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                item.data.content
                    .takeIf { it.isNotBlank() }
                    ?.let { text ->
                        Text(
                            text = text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
            }
        },
        supportingContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (item.medias.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.medias.take(4).forEach { media ->
                            val mediaDescription =
                                media.altText
                                    ?.takeIf { it.isNotBlank() }
                                    ?: when (media.type) {
                                        UiDraftMediaType.IMAGE -> {
                                            stringResource(R.string.compose_image_no_alt)
                                        }

                                        UiDraftMediaType.VIDEO -> {
                                            stringResource(R.string.compose_video_no_alt)
                                        }

                                        UiDraftMediaType.OTHER -> {
                                            media.fileName
                                                ?.takeIf { it.isNotBlank() }
                                                ?: stringResource(R.string.draft_box_attachment_no_description)
                                        }
                                    }
                            when (media.type) {
                                UiDraftMediaType.IMAGE -> {
                                    NetworkImage(
                                        model = media.cachePath.toUiImage(),
                                        contentDescription = mediaDescription,
                                        modifier = Modifier.size(60.dp),
                                        contentScale = ContentScale.Crop,
                                    )
                                }

                                UiDraftMediaType.VIDEO,
                                UiDraftMediaType.OTHER,
                                -> {
                                    Box(
                                        modifier = Modifier.size(60.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        FAIcon(
                                            imageVector =
                                                if (media.type == UiDraftMediaType.VIDEO) {
                                                    FontAwesomeIcons.Solid.Video
                                                } else {
                                                    FontAwesomeIcons.Solid.Pen
                                                },
                                            contentDescription = mediaDescription,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                DraftMetadataText(item)
            }
        },
        trailingContent = {
            if (item.status != UiDraftStatus.SENDING) {
                Box {
                    IconButton(
                        onClick = {
                            showMenu = true
                        },
                    ) {
                        FAIcon(
                            imageVector = FontAwesomeIcons.Solid.EllipsisVertical,
                            contentDescription = stringResource(R.string.more),
                        )
                    }
                    val sendLabel = stringResource(id = R.string.draft_box_send)
                    val retryLabel = stringResource(id = R.string.draft_box_retry)
                    val editLabel = stringResource(id = R.string.draft_box_edit)
                    val deleteLabel = stringResource(id = R.string.delete)
                    val menuItems =
                        buildList {
                            if (item.status == UiDraftStatus.DRAFT) {
                                add(
                                    dev.dimension.flare.ui.component.CouiDropdownItem(
                                        value = DraftMenuAction.Send,
                                        label = sendLabel,
                                        icon = FontAwesomeIcons.Solid.PaperPlane,
                                    ),
                                )
                            }
                            if (item.status == UiDraftStatus.FAILED) {
                                add(
                                    dev.dimension.flare.ui.component.CouiDropdownItem(
                                        value = DraftMenuAction.Retry,
                                        label = retryLabel,
                                        icon = FontAwesomeIcons.Solid.ArrowsRotate,
                                    ),
                                )
                            }
                            add(
                                dev.dimension.flare.ui.component.CouiDropdownItem(
                                    value = DraftMenuAction.Edit,
                                    label = editLabel,
                                    icon = FontAwesomeIcons.Solid.Pen,
                                ),
                            )
                            add(
                                dev.dimension.flare.ui.component.CouiDropdownItem(
                                    value = DraftMenuAction.Delete,
                                    label = deleteLabel,
                                    icon = FontAwesomeIcons.Solid.Trash,
                                    danger = true,
                                ),
                            )
                        }
                    dev.dimension.flare.ui.component.CouiDropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = {
                            showMenu = false
                        },
                        items = menuItems,
                        onItemClick = { action ->
                            showMenu = false
                            when (action) {
                                DraftMenuAction.Send -> onSend()
                                DraftMenuAction.Retry -> onRetry()
                                DraftMenuAction.Edit -> onEdit()
                                DraftMenuAction.Delete -> onDelete()
                            }
                        },
                    )
                }
            }
        },
    )
}

private enum class DraftMenuAction { Send, Retry, Edit, Delete }

@Composable
private fun DraftMetadataText(item: UiDraft) {
    DateTimeText(
        data = item.updatedAt,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        fullTime = true,
    )
}
