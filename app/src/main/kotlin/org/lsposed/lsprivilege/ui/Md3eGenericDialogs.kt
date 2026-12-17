@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.lsposed.lsprivilege.R

@Composable
internal fun Md3eGenericDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.dialogVisible || state.dialogType == DialogType.NONE) return
    val title = stringResource(state.dialogTitleRes)
    when (state.dialogType) {
        DialogType.LIST -> {
            val items = state.dialogItems.ifEmpty {
                state.dialogItemResIds.map { stringResource(it) }
            }
            Md3eListDialog(
                title = title,
                items = items,
                currentIndex = state.dialogCurrentItemIndex,
                onItemSelected = actions::onDialogItemSelected,
                onDismiss = actions::onDialogDismiss,
            )
        }

        DialogType.INPUT -> {
            Md3eDialogSheet(
                title = title,
                onDismissRequest = actions::onDialogDismiss,
            ) {
                OutlinedTextField(
                    value = state.dialogInput,
                    onValueChange = actions::onDialogInputChange,
                    label = { Text(stringResource(state.dialogMessageRes)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                )
                Md3eSheetButtons(
                    cancelText = stringResource(R.string.cancel),
                    onCancel = actions::onDialogDismiss,
                    confirmText = stringResource(state.dialogConfirmLabelRes),
                    onConfirm = { actions.onDialogConfirm(state.dialogInput) },
                )
            }
        }

        DialogType.CONFIRM -> {
            Md3eDialogSheet(
                title = title,
                onDismissRequest = actions::onDialogDismiss,
            ) {
                Md3eDialogMessage(stringResource(state.dialogMessageRes))
                Md3eSheetButtons(
                    cancelText = stringResource(R.string.cancel),
                    onCancel = actions::onDialogDismiss,
                    confirmText = stringResource(R.string.w3_shizuku_hint_enable),
                    onConfirm = { actions.onDialogConfirm("") },
                )
            }
        }

        DialogType.NOTICE -> {
            val uriHandler = LocalUriHandler.current
            Md3eDialogSheet(
                title = title,
                onDismissRequest = actions::onDialogDismiss,
            ) {
                Md3eDialogMessage(stringResource(state.dialogMessageRes))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Md3eSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.dialogDocUrl?.let { url ->
                        Md3eTextButton(
                            text = stringResource(R.string.dialog_open_guide),
                            onClick = { uriHandler.openUri(url) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Md3eFilledButton(
                        text = stringResource(R.string.dialog_dismiss),
                        onClick = actions::onDialogDismiss,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        DialogType.NONE -> Unit
    }
}

@Composable
private fun Md3eDialogMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Md3eListDialog(
    title: String,
    items: List<String>,
    currentIndex: Int,
    onItemSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Md3eDialogSheet(
        title = title,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            items.forEachIndexed { index, item ->
                val label = if (index == currentIndex) {
                    stringResource(R.string.export_current_marker, item)
                } else {
                    item
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onItemSelected(index) }
                        .padding(vertical = Md3eSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (index == currentIndex) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(Md3eSpacing.sm))
        Md3eTextButton(
            text = stringResource(R.string.cancel),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}