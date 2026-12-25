package dev.dimension.flare.ui.screen.status.action

import dev.dimension.flare.ui.component.CouiAlertDialog as AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import dev.dimension.flare.R
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.presenter.invoke
import dev.dimension.flare.ui.presenter.status.action.MastodonReportPresenter
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun MastodonReportDialog(
    userKey: MicroBlogKey,
    statusKey: MicroBlogKey?,
    accountType: AccountType,
    onBack: () -> Unit,
) {
    val state by producePresenter("${userKey}_${accountType}_$statusKey") {
        mastodonReportPresenter(
            userKey = userKey,
            statusKey = statusKey,
            accountType = accountType,
        )
    }

    dev.dimension.flare.ui.component.CouiConfirmDialog(
        onDismissRequest = onBack,
        title = stringResource(R.string.mastodon_report_title),
        message = stringResource(R.string.mastodon_report_description),
        confirmText = stringResource(android.R.string.ok),
        onConfirm = {
            state.report()
            onBack.invoke()
        },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = onBack,
    )
}

@Composable
private fun mastodonReportPresenter(
    userKey: MicroBlogKey,
    statusKey: MicroBlogKey?,
    accountType: AccountType,
) = run {
    val state =
        remember(userKey, statusKey, accountType) {
            MastodonReportPresenter(
                accountType = accountType,
                userKey = userKey,
                statusKey = statusKey,
            )
        }.invoke()
    state
}
