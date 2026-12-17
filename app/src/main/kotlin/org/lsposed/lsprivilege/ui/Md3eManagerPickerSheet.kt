@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.data.ManagerScanner

@Composable
internal fun Md3eManagerPickerSheet(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.managerPickerVisible) return
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var showAll by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = actions::onCloseManagerPicker,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Md3eSpacing.md),
        ) {
            Text(
                text = stringResource(R.string.manager_picker_title),
                modifier = Modifier.padding(horizontal = Md3eSpacing.lg, vertical = Md3eSpacing.xs),
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .selectableGroup(),
            ) {
                item(key = "auto") {
                    Md3eManagerPickerRow(
                        title = stringResource(R.string.manager_summary_auto),
                        subtitle = null,
                        icon = null,
                        selected = state.selectedManagerPackage == null,
                        onClick = { actions.onManagerSelected(null) },
                    )
                }
                if (state.managerCandidates.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(R.string.manager_picker_empty),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Md3eSpacing.lg),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val groups = managerPickerGroups(
                        candidates = state.managerCandidates,
                        nonGki = state.nonGki,
                        showAll = showAll,
                    )
                    md3eManagerGroup(groups.magisk, state, actions)
                    md3eManagerGroup(groups.compatible, state, actions)
                    md3eManagerGroup(
                        groups.visibleIncompatible,
                        state,
                        actions,
                        subtitle = { stringResource(R.string.manager_no_ksud) },
                        muted = true,
                    )
                    md3eManagerGroup(
                        groups.crossFamily,
                        state,
                        actions,
                        subtitle = { candidate ->
                            stringResource(
                                if (candidate.kind == ManagerScanner.Kind.MAGISK) {
                                    R.string.manager_magisk_unsupported
                                } else {
                                    R.string.manager_kernel_unsupported
                                },
                            )
                        },
                        muted = true,
                        enabled = false,
                        selectable = false,
                    )
                    if (groups.anyCrossFamily || groups.anyIncompatible) {
                        item(key = "show-all") {
                            Md3eTextButton(
                                text = stringResource(
                                    if (showAll) R.string.manager_hide_all else R.string.manager_show_all,
                                ),
                                onClick = { showAll = !showAll },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Md3eSpacing.sm),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.md3eManagerGroup(
    candidates: List<ManagerScanner.Candidate>,
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
    subtitle: @Composable (ManagerScanner.Candidate) -> String? = { it.packageName },
    muted: Boolean = false,
    enabled: Boolean = true,
    selectable: Boolean = true,
) {
    items(candidates, key = { it.packageName }) { candidate ->
        Md3eManagerPickerRow(
            title = candidate.label,
            subtitle = subtitle(candidate),
            icon = candidate,
            selected = selectable && state.selectedManagerPackage == candidate.packageName,
            muted = muted,
            enabled = enabled,
            onClick = { if (selectable) actions.onManagerSelected(candidate.packageName) },
        )
    }
}

@Composable
private fun Md3eManagerPickerRow(
    title: String,
    subtitle: String?,
    icon: ManagerScanner.Candidate?,
    selected: Boolean,
    muted: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val bitmap = remember(icon) {
        icon?.let { loadManagerIcon(packageManager, it.packageName) }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .alpha(if (muted) 0.68f else 1f)
            .padding(horizontal = Md3eSpacing.lg, vertical = Md3eSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        RadioButton(selected = selected, onClick = null, enabled = enabled)
    }
}

