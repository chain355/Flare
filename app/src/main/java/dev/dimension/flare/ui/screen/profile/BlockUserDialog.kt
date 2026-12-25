package dev.dimension.flare.ui.screen.profile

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
import dev.dimension.flare.ui.presenter.profile.BlockUserPresenter
import dev.dimension.flare.ui.presenter.profile.MuteUserPresenter
import dev.dimension.flare.ui.presenter.profile.UnblockUserPresenter
import dev.dimension.flare.ui.presenter.profile.UnmuteUserPresenter
import moe.tlaster.precompose.molecule.producePresenter

@Composable
internal fun BlockUserDialog(
    accountType: AccountType?,
    userKey: MicroBlogKey,
    onBack: () -> Unit,
) {
    val state by producePresenter("block_user_${accountType}_$userKey") {
        remember {
            BlockUserPresenter(accountType, userKey)
        }.body()
    }
    CouiConfirmDialog(
    onDismissRequest = onBack,
    title = stringResource(id = R.string.block_user_title),
    message = stringResource(id = R.string.block_user_description),
    confirmText = stringResource(id = android.R.string.ok),
    onConfirm = {
                    state.confirm()
                    onBack.invoke()
                
    },
    dismissText = stringResource(id = android.R.string.cancel),
    onDismiss = onBack,
)
}

@Composable
internal fun MuteUserDialog(
    accountType: AccountType?,
    userKey: MicroBlogKey,
    onBack: () -> Unit,
) {
    val state by producePresenter("mute_user_${accountType}_$userKey") {
        remember {
            MuteUserPresenter(accountType, userKey)
        }.body()
    }
    CouiConfirmDialog(
    onDismissRequest = onBack,
    title = stringResource(id = R.string.mute_user_title),
    message = stringResource(id = R.string.mute_user_description),
    confirmText = stringResource(id = android.R.string.ok),
    onConfirm = {
                    state.confirm()
                    onBack.invoke()
                
    },
    dismissText = stringResource(id = android.R.string.cancel),
    onDismiss = onBack,
)
}

@Composable
internal fun UnblockUserDialog(
    accountType: AccountType?,
    userKey: MicroBlogKey,
    onBack: () -> Unit,
) {
    val state by producePresenter("unblock_user_${accountType}_$userKey") {
        remember {
            UnblockUserPresenter(accountType, userKey)
        }.body()
    }
    CouiConfirmDialog(
    onDismissRequest = onBack,
    title = stringResource(id = R.string.unblock_user_title),
    message = stringResource(id = R.string.unblock_user_description),
    confirmText = stringResource(id = android.R.string.ok),
    onConfirm = {
                    state.confirm()
                    onBack.invoke()
                
    },
    dismissText = stringResource(id = android.R.string.cancel),
    onDismiss = onBack,
)
}

@Composable
internal fun UnmuteUserDialog(
    accountType: AccountType?,
    userKey: MicroBlogKey,
    onBack: () -> Unit,
) {
    val state by producePresenter("unmute_user_${accountType}_$userKey") {
        remember {
            UnmuteUserPresenter(accountType, userKey)
        }.body()
    }
    CouiConfirmDialog(
    onDismissRequest = onBack,
    title = stringResource(id = R.string.unmute_user_title),
    message = stringResource(id = R.string.unmute_user_description),
    confirmText = stringResource(id = android.R.string.ok),
    onConfirm = {
                    state.confirm()
                    onBack.invoke()
                
    },
    dismissText = stringResource(id = android.R.string.cancel),
    onDismiss = onBack,
)
}

@Composable
internal fun ReportUserDialog(
    accountType: AccountType?,
    userKey: MicroBlogKey,
    onBack: () -> Unit,
) {
    CouiConfirmDialog(
    onDismissRequest = onBack,
    title = stringResource(id = R.string.report_user_title),
    message = stringResource(id = R.string.report_user_description),
    confirmText = stringResource(id = android.R.string.ok),
    onConfirm = {
                    onBack.invoke()
                
    },
    dismissText = stringResource(id = android.R.string.cancel),
    onDismiss = onBack,
)
}
