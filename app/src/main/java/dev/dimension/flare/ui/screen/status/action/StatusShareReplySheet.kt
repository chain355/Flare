package dev.dimension.flare.ui.screen.status.action

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.status.StatusShareReplyList
import dev.dimension.flare.ui.presenter.status.StatusSharePresenter

@Composable
internal fun StatusShareReplySheet(state: StatusSharePresenter.State) {
    // COUI 确认弹窗样式（凝光材质 + 主题色确认键）：标题「选择回复」+ 内容（计数/清空/回复列表）
    // + 取消/完成。内容槽高度不人为设限：弹窗自身 weight+scroll 铺满剩余空间。
    // （此前是 Material 半屏 sheet，样式不统一。）
    dev.dimension.flare.ui.component.CouiContentDialog(
        onDismissRequest = state::cancelSelection,
        title = stringResource(R.string.share_replies_title),
        confirmText = stringResource(R.string.share_replies_done),
        onConfirm = state::confirmSelection,
        dismissText = stringResource(R.string.share_replies_cancel),
        onDismiss = state::cancelSelection,
        content = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.share_replies_count, state.selectedCount),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = state::clearSelection, enabled = state.selectedCount > 0) {
                    Text(stringResource(R.string.share_replies_clear))
                }
            }
            // LazyColumn 在弹窗 content 槽（verticalScroll 内无界测量）会崩溃，
            // 列表自带有界上界；其余高度（标题/按钮/弹窗边距）交给弹窗。
            StatusShareReplyList(
                state,
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = dev.dimension.flare.ui.component.couiDialogContentMaxHeight(reserved = 320.dp)),
            )
        },
    )
}
