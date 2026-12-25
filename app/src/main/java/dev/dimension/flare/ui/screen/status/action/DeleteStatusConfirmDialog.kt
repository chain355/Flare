package dev.dimension.flare.ui.screen.status.action

import dev.dimension.flare.ui.component.CouiConfirmDialog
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
import dev.dimension.flare.ui.presenter.status.action.DeleteStatusPresenter
import dev.dimension.flare.ui.presenter.status.action.DeleteStatusState
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun DeleteStatusConfirmDialog(
    statusKey: MicroBlogKey,
    accountType: AccountType,
    onBack: () -> Unit,
) {
    val state by producePresenter(key = "DeleteStatusPresenter_${accountType}_$statusKey") {
        deleteStatusConfirmPresenter(
            statusKey = statusKey,
            accountType = accountType,
        )
    }

    CouiConfirmDialog(
        onDismissRequest = onBack,
        title = stringResource(id = R.string.delete_status_title),
        message = stringResource(id = R.string.delete_status_message),
        confirmText = stringResource(id = android.R.string.ok),
        onConfirm = {
            state.delete()
            onBack.invoke()
        },
        dismissText = stringResource(id = android.R.string.cancel),
        onDismiss = onBack,
    )
}

@Composable
private fun deleteStatusConfirmPresenter(
    statusKey: MicroBlogKey,
    accountType: AccountType,
) = run {
    val state =
        remember(accountType, statusKey) {
            DeleteStatusPresenter(
                accountType = accountType,
                statusKey = statusKey,
            )
        }.invoke()

    object : DeleteStatusState by state {
    }
}
