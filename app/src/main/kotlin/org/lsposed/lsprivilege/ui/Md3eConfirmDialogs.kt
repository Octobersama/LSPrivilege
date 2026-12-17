@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package org.lsposed.lsprivilege.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import org.lsposed.lsprivilege.R

@Composable
internal fun Md3eOverwriteDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.overwriteDialogVisible) return
    Md3eDialogSheet(
        title = stringResource(R.string.overwrite_title),
        onDismissRequest = actions::onOverwriteDismiss,
    ) {
        Text(
            text = stringResource(R.string.overwrite_message, state.overwriteMessage),
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Md3eSheetButtons(
            cancelText = stringResource(R.string.cancel),
            onCancel = actions::onOverwriteDismiss,
            confirmText = stringResource(R.string.overwrite_yes),
            onConfirm = actions::onOverwriteConfirm,
        )
    }
}

@Composable
internal fun Md3ePostProcessCountdownDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (state.postProcessCountdown <= 0) return
    Md3ePostProcessSheet(
        title = stringResource(
            R.string.post_process_countdown_title,
            state.postProcessCountdown,
        ),
        message = stringResource(
            R.string.post_process_countdown_message,
            rebootLabel(state),
        ),
        confirmText = stringResource(R.string.post_process_run_now),
        onDismiss = actions::onCancelPostProcess,
        onConfirm = actions::onPostProcessNow,
    )
}

@Composable
internal fun Md3ePostProcessConfirmDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.postProcessDialogVisible) return
    Md3ePostProcessSheet(
        title = stringResource(R.string.post_process_confirm_title),
        message = stringResource(
            R.string.post_process_countdown_message,
            rebootLabel(state),
        ),
        confirmText = stringResource(R.string.post_process_execute),
        onDismiss = actions::onCancelPostProcess,
        onConfirm = actions::onPostProcessNow,
    )
}

@Composable
private fun rebootLabel(state: LSPrivilegeUiState): String = stringResource(
    if (state.nonGki) {
        R.string.post_process_pseudo_reboot_full
    } else {
        R.string.post_process_soft_reboot_full
    },
)

@Composable
private fun Md3ePostProcessSheet(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Md3eDialogSheet(
        title = title,
        onDismissRequest = onDismiss,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Md3eSheetButtons(
            cancelText = stringResource(R.string.cancel),
            onCancel = onDismiss,
            confirmText = confirmText,
            onConfirm = onConfirm,
        )
    }
}