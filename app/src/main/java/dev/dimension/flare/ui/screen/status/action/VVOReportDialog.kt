package dev.dimension.flare.ui.screen.status.action

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.CouiConfirmDialog

/**
 * 微博举报入口：微博开放接口暂不支持应用内直接提交举报，
 * 给出一致的 COUI 确认弹窗，并引导到微博官方举报中心页面。
 */
@Composable
internal fun VVOReportDialog(
    onBack: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    CouiConfirmDialog(
        onDismissRequest = onBack,
        title = stringResource(id = R.string.report_title),
        message = stringResource(id = R.string.vvo_report_description),
        confirmText = stringResource(id = R.string.vvo_report_open),
        onConfirm = {
            uriHandler.openUri("https://service.account.weibo.com/reportviolation")
            onBack.invoke()
        },
        dismissText = stringResource(id = android.R.string.cancel),
        onDismiss = onBack,
    )
}
