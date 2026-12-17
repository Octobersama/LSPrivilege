@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.domain.model.ShizukuStatus

@Composable
internal fun Md3eMainScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val listState = rememberLazyListState()
    LaunchedEffect(state.postProcessVisible) {
        if (state.postProcessVisible) listState.animateScrollToItem(0)
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .imePadding(),
            contentPadding = md3ePagePadding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(Md3eSpacing.md),
        ) {
            if (state.postProcessVisible || state.postProcessRunning) {
                item(key = "postProcess") {
                    Md3ePostProcessCard(state, actions)
                }
            }
            item(key = "status") {
                Md3eActivationStatusCard(state, actions)
            }
            item(key = "device") {
                Md3eDeviceInfoCard(state)
            }
            item(key = "controls") {
                Md3eControlPanel(state, actions)
            }
            item(key = "advanced") {
                Md3eGroup {
                    item(key = "advanced") {
                        Md3eChevronRow(
                            title = stringResource(R.string.advanced_settings),
                            summary = stringResource(R.string.advanced_settings_summary),
                            leadingIcon = Icons.Rounded.Tune,
                            onClick = actions::onOpenAdvanced,
                        )
                    }
                }
            }
            item(key = "run") {
                Md3eRunButton(state, actions)
            }
        }
    }
}

@Composable
private fun Md3ePostProcessCard(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(Md3eSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.post_process_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
            Text(
                text = stringResource(
                    state.postProcessHintRes.takeIf { it != 0 }
                        ?: R.string.post_process_install_hint_magisk,
                    stringResource(
                        if (state.nonGki) {
                            R.string.post_process_pseudo_reboot_full
                        } else {
                            R.string.post_process_soft_reboot_full
                        },
                    ),
                ),
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
            )
            Md3eFilledButton(
                text = stringResource(
                    when {
                        state.postProcessRunning -> R.string.post_process_running
                        state.nonGki -> R.string.post_process_pseudo_reboot
                        else -> R.string.post_process_soft_reboot
                    },
                ),
                onClick = actions::onPostProcess,
                enabled = !state.postProcessRunning,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

internal enum class Md3eActivationTone {
    READY,
    MISSING,
    ACTION_REQUIRED,
}

internal enum class Md3eActivationAction {
    STATUS_CLICK,
    OPEN_PARAMETERS,
}

internal data class Md3eActivationStatus(
    val tone: Md3eActivationTone,
    val titleRes: Int,
    val summaryRes: Int,
    val icon: ImageVector,
    val action: Md3eActivationAction,
)

internal fun md3eActivationStatus(state: LSPrivilegeUiState): Md3eActivationStatus {
    val accessReady = !state.shizukuEnabled || state.shizukuStatus == ShizukuStatus.READY
    val ready = state.kernelSupported && state.executionHasProfile &&
        state.profileInvalidPaths.isEmpty() && accessReady
    val missing = !state.kernelSupported || !state.executionHasProfile
    val tone = when {
        ready -> Md3eActivationTone.READY
        missing -> Md3eActivationTone.MISSING
        else -> Md3eActivationTone.ACTION_REQUIRED
    }
    val icon = when (tone) {
        Md3eActivationTone.READY -> Icons.Rounded.CheckCircleOutline
        Md3eActivationTone.MISSING -> Icons.Rounded.RemoveCircleOutline
        Md3eActivationTone.ACTION_REQUIRED -> Icons.Rounded.ErrorOutline
    }
    val titleRes = when {
        ready -> R.string.kernel_supported
        !state.kernelSupported -> R.string.kernel_unsupported
        !state.executionHasProfile -> R.string.kernel_profile_required
        else -> if (state.profileInvalidPaths.isNotEmpty()) {
            R.string.kernel_profile_invalid
        } else {
            R.string.shizuku_label
        }
    }
    val summaryRes = when {
        ready && state.shizukuEnabled -> R.string.kernel_profile_ready_shizuku
        ready -> R.string.kernel_profile_ready
        !state.kernelSupported -> R.string.kernel_unsupported_summary
        !state.executionHasProfile -> R.string.kernel_profile_required_summary
        state.profileInvalidPaths.isNotEmpty() -> R.string.kernel_profile_invalid_summary
        state.shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED ->
            R.string.shizuku_status_permission_required

        else -> R.string.shizuku_status_not_running
    }
    val action = if (state.kernelSupported && state.executionHasProfile &&
        state.profileInvalidPaths.isEmpty() && !accessReady
    ) {
        Md3eActivationAction.STATUS_CLICK
    } else {
        Md3eActivationAction.OPEN_PARAMETERS
    }
    return Md3eActivationStatus(tone, titleRes, summaryRes, icon, action)
}

@Composable
private fun Md3eActivationStatusCard(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    val status = md3eActivationStatus(state)
    val scheme = MaterialTheme.colorScheme
    val container: Color
    val content: Color
    when (status.tone) {
        Md3eActivationTone.READY -> {
            container = scheme.secondaryContainer
            content = scheme.onSecondaryContainer
        }

        Md3eActivationTone.MISSING -> {
            container = scheme.errorContainer
            content = scheme.onErrorContainer
        }

        Md3eActivationTone.ACTION_REQUIRED -> {
            container = scheme.tertiaryContainer
            content = scheme.onTertiaryContainer
        }
    }
    val action = when (status.action) {
        Md3eActivationAction.STATUS_CLICK -> actions::onStatusClick
        Md3eActivationAction.OPEN_PARAMETERS -> actions::onOpenParameters
    }
    Surface(
        onClick = action,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(Md3eSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.md),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(status.titleRes),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = content,
                )
                Spacer(Modifier.height(Md3eSpacing.xs))
                Text(
                    text = stringResource(status.summaryRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = content.copy(alpha = 0.82f),
                )
            }
            Surface(
                shape = CircleShape,
                color = content.copy(alpha = 0.12f),
                contentColor = content,
            ) {
                Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = status.icon,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Md3eDeviceInfoCard(state: LSPrivilegeUiState) {
    Md3eGroup {
        item(key = "deviceInfo") {
            SelectionContainer {
                Column(
                    modifier = Modifier.padding(Md3eSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
                ) {
                    Md3eDeviceInfoRow(
                        icon = Icons.Rounded.Smartphone,
                        title = stringResource(R.string.device_label),
                        value = state.deviceName,
                    )
                    Md3eDeviceInfoRow(
                        icon = Icons.Rounded.Memory,
                        title = stringResource(R.string.soc_label),
                        value = state.socName,
                    )
                    Md3eDeviceInfoRow(
                        icon = Icons.Rounded.Terminal,
                        title = stringResource(R.string.kernel_label),
                        value = state.kernelRelease,
                        monospace = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun Md3eDeviceInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    monospace: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                modifier = Modifier.fillMaxWidth(),
                style = if (monospace) {
                    MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 20.sp,
                    )
                } else {
                    MaterialTheme.typography.bodyLarge
                },
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = true,
            )
        }
    }
}

@Composable
private fun Md3eControlPanel(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    Md3eGroup {
        item(key = "manager") {
            val chosenManager = state.managerCandidates
                .firstOrNull { it.packageName == state.selectedManagerPackage }
                ?.label
                ?: state.selectedManagerPackage
            Md3eChevronRow(
                title = stringResource(R.string.manager_label),
                summary = chosenManager ?: stringResource(R.string.manager_summary_auto),
                leadingIcon = Icons.Rounded.AdminPanelSettings,
                onClick = actions::onOpenManagerPicker,
            )
        }
        if (state.cpuPairLabels.isNotEmpty()) {
            item(key = "cpuPair") {
                val customPair = state.customCpuPair
                val customSummary = customPair?.let {
                    stringResource(R.string.cpu_pair_custom, "${it.primary}, ${it.consumer}")
                }
                Md3eDropdownRow(
                    title = stringResource(R.string.cpu_pair_label),
                    items = state.cpuPairLabels,
                    selectedIndex = if (customPair == null) state.cpuPairIndex else -1,
                    onSelectedIndexChange = actions::onCpuPairSelected,
                    leadingIcon = Icons.Rounded.Memory,
                    value = customSummary,
                )
            }
        }
        item(key = "safeMode") {
            Md3eSwitchRow(
                title = stringResource(R.string.safe_mode_label),
                summary = stringResource(R.string.safe_mode_summary),
                checked = state.safeModeEnabled,
                onCheckedChange = actions::onSafeModeChanged,
                leadingIcon = Icons.Rounded.Security,
            )
        }
        item(key = "shizuku") {
            Md3eSwitchRow(
                title = stringResource(R.string.shizuku_label),
                summary = stringResource(
                    when {
                        !state.shizukuEnabled -> R.string.shizuku_summary
                        state.shizukuStatus == ShizukuStatus.READY -> R.string.shizuku_status_ready
                        state.shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED ->
                            R.string.shizuku_status_permission_required

                        state.shizukuStatus == ShizukuStatus.NOT_RUNNING ->
                            R.string.shizuku_status_not_running

                        else -> R.string.shizuku_status_checking
                    },
                ),
                checked = state.shizukuEnabled,
                onCheckedChange = actions::onShizukuChanged,
                leadingIcon = Icons.Rounded.Terminal,
            )
        }
    }
}

@Composable
private fun Md3eRunButton(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    val running = state.running || state.postProcessRunning || state.postProcessCountdown > 0
    val supported = state.kernelSupported && state.executionHasProfile &&
        (!state.shizukuEnabled || state.shizukuStatus == ShizukuStatus.READY)
    val profileValid = state.profileInvalidPaths.isEmpty()
    val canRun = supported && profileValid
    val blocked = !canRun && !running
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = if (canRun) actions::onRun else actions::onProfileInvalid,
        enabled = !running,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = Md3ePillShape,
        contentPadding = PaddingValues(horizontal = Md3eSpacing.lg, vertical = Md3eSpacing.sm),
        colors = if (blocked) {
            androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = scheme.onSurface.copy(alpha = 0.12f),
                contentColor = scheme.onSurface.copy(alpha = 0.38f),
                disabledContainerColor = scheme.onSurface.copy(alpha = 0.12f),
                disabledContentColor = scheme.onSurface.copy(alpha = 0.38f),
            )
        } else {
            androidx.compose.material3.ButtonDefaults.buttonColors()
        },
    ) {
        if (running) {
            LoadingIndicator(
                modifier = Modifier.size(20.dp),
                color = LocalContentColor.current,
            )
            Spacer(Modifier.width(Md3eSpacing.xs))
        }
        Text(
            text = stringResource(if (running) R.string.action_running else R.string.action_run),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

