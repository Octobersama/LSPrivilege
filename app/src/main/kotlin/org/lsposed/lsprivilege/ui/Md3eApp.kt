@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.data.ManagerScanner
import org.lsposed.lsprivilege.domain.model.ShizukuStatus
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

/** Mitigates the state→composition→NavDisplay pipeline for primary navigation actions. */
private class Md3eImmediateNavigationActions(
    private val delegate: LSPrivilegeActions,
    private val backStack: NavBackStack,
) : LSPrivilegeActions by delegate {
    override fun onOpenAdvanced() {
        backStack.ensure(LSPrivilegeScreen.Advanced)
        delegate.onOpenAdvanced()
    }

    override fun onOpenParameters() {
        backStack.ensure(LSPrivilegeScreen.Advanced)
        backStack.ensure(LSPrivilegeScreen.Parameters)
        delegate.onOpenParameters()
    }

    override fun onOpenLoadConfig() {
        backStack.ensure(LSPrivilegeScreen.Advanced)
        backStack.ensure(LSPrivilegeScreen.Parameters)
        backStack.ensure(LSPrivilegeScreen.LoadConfig)
        delegate.onOpenLoadConfig()
    }

    override fun onShowAbout() {
        backStack.ensure(LSPrivilegeScreen.Advanced)
        backStack.ensure(LSPrivilegeScreen.About)
        delegate.onShowAbout()
    }

    override fun onCloseAdvanced() {
        backStack.popIfTop(LSPrivilegeScreen.Advanced)
        delegate.onCloseAdvanced()
    }

    override fun onCloseAbout() {
        backStack.popIfTop(LSPrivilegeScreen.About)
        delegate.onCloseAbout()
    }

    override fun onCloseParameters() {
        backStack.popIfTop(LSPrivilegeScreen.Parameters)
        delegate.onCloseParameters()
    }

    override fun onCloseLoadConfig() {
        backStack.popIfTop(LSPrivilegeScreen.LoadConfig)
        delegate.onCloseLoadConfig()
    }
}

private fun NavBackStack.ensure(screen: LSPrivilegeScreen) {
    if (none { it == screen }) add(screen)
}

private fun NavBackStack.popIfTop(screen: LSPrivilegeScreen) {
    if (lastOrNull() == screen) removeAt(lastIndex)
}

@Composable
internal fun Md3ePrivilegeApp(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
    darkTheme: Boolean,
) {
    Md3eTheme(darkTheme = darkTheme, dynamicColorEnabled = state.dynamicColorEnabled) {
        val desiredPath = navigationPath(state)
        val backStack = remember {
            navBackStackOf(LSPrivilegeScreen.Main).apply { addAll(desiredPath.drop(1)) }
        }
        val immediateActions = remember(actions, backStack) {
            Md3eImmediateNavigationActions(actions, backStack)
        }
        SideEffect { syncNavigationPath(backStack, desiredPath) }
        val swipeBack = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
            NavSwipeDirection.RightToLeft
        } else {
            NavSwipeDirection.LeftToRight
        }
        val backdropColor = MaterialTheme.colorScheme.surfaceContainer
        val navEffects = remember(backdropColor) { md3eNavEffects(backdropColor) }
        var dialogWasVisible by remember { mutableStateOf(state.dialogVisible) }
        LaunchedEffect(state.dialogVisible) {
            if (dialogWasVisible && !state.dialogVisible) actions.onDialogDismissFinished()
            dialogWasVisible = state.dialogVisible
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor),
        ) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
                transition = Md3eNavTransition,
                effects = navEffects,
                onBack = {
                    handleAppBack(state, actions) {
                        val screen = backStack.lastOrNull() as? LSPrivilegeScreen
                        if (screen != null && screen != LSPrivilegeScreen.Main) {
                            closeScreen(screen, actions)
                            backStack.removeAt(backStack.lastIndex)
                        }
                    }
                },
            ) {
                entry<LSPrivilegeScreen.Main>(swipeDismiss = NavSwipeDirection.None) {
                    Md3eScreenContent(LSPrivilegeScreen.Main, state, immediateActions)
                }
                entry<LSPrivilegeScreen.Advanced>(swipeDismiss = swipeBack) {
                    Md3eScreenContent(LSPrivilegeScreen.Advanced, state, immediateActions)
                }
                entry<LSPrivilegeScreen.About>(swipeDismiss = swipeBack) {
                    Md3eScreenContent(LSPrivilegeScreen.About, state, immediateActions)
                }
                entry<LSPrivilegeScreen.Parameters>(swipeDismiss = swipeBack) {
                    Md3eScreenContent(LSPrivilegeScreen.Parameters, state, immediateActions)
                }
                entry<LSPrivilegeScreen.LoadConfig>(swipeDismiss = swipeBack) {
                    Md3eScreenContent(LSPrivilegeScreen.LoadConfig, state, immediateActions)
                }
                entry<LSPrivilegeScreen.Builtin>(swipeDismiss = swipeBack) {
                    Md3eScreenContent(LSPrivilegeScreen.Builtin, state, immediateActions)
                }
                entry<LSPrivilegeScreen.UserProfileDetail>(swipeDismiss = swipeBack) { screen ->
                    Md3eScreenContent(screen, state, immediateActions)
                }
                entry<LSPrivilegeScreen.ProfileOverride>(swipeDismiss = swipeBack) {
                    Md3eScreenContent(LSPrivilegeScreen.ProfileOverride, state, immediateActions)
                }
                entry<LSPrivilegeScreen.AdvancedOverride>(swipeDismiss = swipeBack) {
                    Md3eScreenContent(LSPrivilegeScreen.AdvancedOverride, state, immediateActions)
                }
            }
            Md3eGenericDialog(state, actions)
            Md3eOverwriteDialog(state, actions)
            Md3ePostProcessCountdownDialog(state, actions)
            Md3ePostProcessConfirmDialog(state, actions)
            Md3eExecutionSheet(state, actions)
            Md3eManagerPickerSheet(state, actions)
        }
    }
}

@Composable
private fun Md3eScreenContent(
    screen: LSPrivilegeScreen,
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    when (screen) {
        LSPrivilegeScreen.Main -> Md3eMainScreen(state, actions)
        LSPrivilegeScreen.Advanced -> Md3eAdvancedScreen(state, actions)
        LSPrivilegeScreen.About -> Md3eAboutScreen(actions::onCloseAbout)
        LSPrivilegeScreen.Parameters -> Md3eParameterScreen(state, actions)
        LSPrivilegeScreen.LoadConfig -> Md3eLoadConfigScreen(state, actions)
        LSPrivilegeScreen.Builtin -> Md3eBuiltinProfileScreen(state, actions)
        is LSPrivilegeScreen.UserProfileDetail ->
            Md3eUserProfileDetailScreen(state, actions, screen.name)

        LSPrivilegeScreen.ProfileOverride -> Md3eProfileOverrideScreen(state, actions)
        LSPrivilegeScreen.AdvancedOverride -> Md3eAdvancedOverrideScreen(state, actions)
    }
}

@Composable
private fun Md3eMainScreen(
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
                    item {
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
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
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

@Composable
private fun Md3eActivationStatusCard(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    val accessReady = !state.shizukuEnabled || state.shizukuStatus == ShizukuStatus.READY
    val ready = state.kernelSupported && state.executionHasProfile &&
        state.profileInvalidPaths.isEmpty() && accessReady
    val missing = !state.kernelSupported || !state.executionHasProfile
    val scheme = MaterialTheme.colorScheme
    val container: Color
    val content: Color
    val icon = when {
        ready -> {
            container = scheme.secondaryContainer
            content = scheme.onSecondaryContainer
            Icons.Rounded.CheckCircleOutline
        }

        missing -> {
            container = scheme.errorContainer
            content = scheme.onErrorContainer
            Icons.Rounded.RemoveCircleOutline
        }

        else -> {
            container = scheme.tertiaryContainer
            content = scheme.onTertiaryContainer
            Icons.Rounded.ErrorOutline
        }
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
        actions::onStatusClick
    } else {
        actions::onOpenParameters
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
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = content,
                )
                Spacer(Modifier.height(Md3eSpacing.xs))
                Text(
                    text = stringResource(summaryRes),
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
                        imageVector = icon,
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
        item {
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
        item {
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
            item {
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
        item {
            Md3eSwitchRow(
                title = stringResource(R.string.safe_mode_label),
                summary = stringResource(R.string.safe_mode_summary),
                checked = state.safeModeEnabled,
                onCheckedChange = actions::onSafeModeChanged,
                leadingIcon = Icons.Rounded.Security,
            )
        }
        item {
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

@Composable
private fun Md3eExecutionSheet(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.executionSheetVisible) return
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(
        onDismissRequest = {
            if (state.executionSheetDismissible) actions.onCloseExecutionSheet()
        },
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Md3eSpacing.md)
                .padding(bottom = Md3eSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.log_title),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                )
                FilledTonalIconButton(onClick = actions::onCopyLogs) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.action_copy),
                    )
                }
                Spacer(Modifier.width(Md3eSpacing.xs))
                IconButton(
                    onClick = actions::onCloseExecutionSheet,
                    enabled = state.executionSheetDismissible,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                    )
                }
            }
            Spacer(Modifier.height(Md3eSpacing.sm))
            Md3eLogPanel(
                lines = state.logLines,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 520.dp),
            )
        }
    }
}

@Composable
private fun Md3eLogPanel(
    lines: List<LSPrivilegeLogLine>,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.scrollToItem(lines.lastIndex)
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = Md3eTerminalSurface,
        contentColor = Md3eTerminalContent,
    ) {
        SelectionContainer {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().padding(Md3eSpacing.sm),
            ) {
                items(lines) { line ->
                    Text(
                        text = line.text.trimEnd('\r', '\n'),
                        color = lineColor(line.color),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                    )
                }
            }
        }
    }
}

@Composable
private fun Md3eManagerPickerSheet(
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
                    items(groups.magisk, key = { it.packageName }) { candidate ->
                        Md3eManagerPickerRow(
                            title = candidate.label,
                            subtitle = candidate.packageName,
                            icon = candidate,
                            selected = state.selectedManagerPackage == candidate.packageName,
                            onClick = { actions.onManagerSelected(candidate.packageName) },
                        )
                    }
                    items(groups.compatible, key = { it.packageName }) { candidate ->
                        Md3eManagerPickerRow(
                            title = candidate.label,
                            subtitle = candidate.packageName,
                            icon = candidate,
                            selected = state.selectedManagerPackage == candidate.packageName,
                            onClick = { actions.onManagerSelected(candidate.packageName) },
                        )
                    }
                    items(groups.visibleIncompatible, key = { it.packageName }) { candidate ->
                        Md3eManagerPickerRow(
                            title = candidate.label,
                            subtitle = stringResource(R.string.manager_no_ksud),
                            icon = candidate,
                            selected = state.selectedManagerPackage == candidate.packageName,
                            muted = true,
                            onClick = { actions.onManagerSelected(candidate.packageName) },
                        )
                    }
                    items(groups.crossFamily, key = { it.packageName }) { candidate ->
                        val magiskUnsupported = candidate.kind == ManagerScanner.Kind.MAGISK
                        Md3eManagerPickerRow(
                            title = candidate.label,
                            subtitle = stringResource(
                                if (magiskUnsupported) {
                                    R.string.manager_magisk_unsupported
                                } else {
                                    R.string.manager_kernel_unsupported
                                },
                            ),
                            icon = candidate,
                            selected = false,
                            muted = true,
                            enabled = false,
                            onClick = {},
                        )
                    }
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

@Composable
private fun Md3eGenericDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.dialogVisible || state.dialogType == DialogType.NONE) return
    val title = stringResource(state.dialogTitleRes)
    val dialogShape = MaterialTheme.shapes.extraLarge
    val dialogContainer = MaterialTheme.colorScheme.surfaceContainerHigh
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
            AlertDialog(
                onDismissRequest = actions::onDialogDismiss,
                title = { Text(title) },
                text = {
                    OutlinedTextField(
                        value = state.dialogInput,
                        onValueChange = actions::onDialogInputChange,
                        label = { Text(stringResource(state.dialogMessageRes)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                    )
                },
                confirmButton = {
                    Md3eTextButton(
                        text = stringResource(state.dialogConfirmLabelRes),
                        onClick = { actions.onDialogConfirm(state.dialogInput) },
                    )
                },
                dismissButton = {
                    Md3eTextButton(
                        text = stringResource(R.string.cancel),
                        onClick = actions::onDialogDismiss,
                    )
                },
                shape = dialogShape,
                containerColor = dialogContainer,
                tonalElevation = 0.dp,
            )
        }

        DialogType.CONFIRM -> {
            AlertDialog(
                onDismissRequest = actions::onDialogDismiss,
                title = { Text(title) },
                text = {
                    Text(
                        text = stringResource(state.dialogMessageRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    Md3eTextButton(
                        text = stringResource(R.string.w3_shizuku_hint_enable),
                        onClick = { actions.onDialogConfirm("") },
                    )
                },
                dismissButton = {
                    Md3eTextButton(
                        text = stringResource(R.string.cancel),
                        onClick = actions::onDialogDismiss,
                    )
                },
                shape = dialogShape,
                containerColor = dialogContainer,
                tonalElevation = 0.dp,
            )
        }

        DialogType.NOTICE -> {
            val uriHandler = LocalUriHandler.current
            AlertDialog(
                onDismissRequest = actions::onDialogDismiss,
                title = { Text(title) },
                text = {
                    Text(
                        text = stringResource(state.dialogMessageRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    Md3eTextButton(
                        text = stringResource(R.string.dialog_dismiss),
                        onClick = actions::onDialogDismiss,
                    )
                },
                dismissButton = state.dialogDocUrl?.let { url ->
                    {
                        Md3eTextButton(
                            text = stringResource(R.string.dialog_open_guide),
                            onClick = { uriHandler.openUri(url) },
                        )
                    }
                },
                shape = dialogShape,
                containerColor = dialogContainer,
                tonalElevation = 0.dp,
            )
        }

        DialogType.NONE -> Unit
    }
}

@Composable
private fun Md3eListDialog(
    title: String,
    items: List<String>,
    currentIndex: Int,
    onItemSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = Md3eSpacing.lg),
            ) {
                Text(
                    text = title,
                    modifier = Modifier.padding(horizontal = Md3eSpacing.lg),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Md3eSpacing.sm))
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
                            .padding(horizontal = Md3eSpacing.lg, vertical = Md3eSpacing.md),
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
                Spacer(Modifier.height(Md3eSpacing.sm))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Md3eSpacing.sm),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Md3eTextButton(
                        text = stringResource(R.string.cancel),
                        onClick = onDismiss,
                    )
                }
            }
        }
    }
}

@Composable
private fun Md3eOverwriteDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.overwriteDialogVisible) return
    AlertDialog(
        onDismissRequest = actions::onOverwriteDismiss,
        title = { Text(stringResource(R.string.overwrite_title)) },
        text = {
            Text(
                text = stringResource(R.string.overwrite_message, state.overwriteMessage),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Md3eTextButton(
                text = stringResource(R.string.overwrite_yes),
                onClick = actions::onOverwriteConfirm,
            )
        },
        dismissButton = {
            Md3eTextButton(
                text = stringResource(R.string.cancel),
                onClick = actions::onOverwriteDismiss,
            )
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
    )
}

@Composable
private fun Md3ePostProcessCountdownDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (state.postProcessCountdown <= 0) return
    val rebootLabel = stringResource(
        if (state.nonGki) {
            R.string.post_process_pseudo_reboot_full
        } else {
            R.string.post_process_soft_reboot_full
        },
    )
    AlertDialog(
        onDismissRequest = actions::onCancelPostProcess,
        title = {
            Text(stringResource(R.string.post_process_countdown_title, state.postProcessCountdown))
        },
        text = {
            Text(
                text = stringResource(R.string.post_process_countdown_message, rebootLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Md3eTextButton(
                text = stringResource(R.string.post_process_run_now),
                onClick = actions::onPostProcessNow,
            )
        },
        dismissButton = {
            Md3eTextButton(
                text = stringResource(R.string.cancel),
                onClick = actions::onCancelPostProcess,
            )
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
    )
}

@Composable
private fun Md3ePostProcessConfirmDialog(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    if (!state.postProcessDialogVisible) return
    val rebootLabel = stringResource(
        if (state.nonGki) {
            R.string.post_process_pseudo_reboot_full
        } else {
            R.string.post_process_soft_reboot_full
        },
    )
    AlertDialog(
        onDismissRequest = actions::onCancelPostProcess,
        title = { Text(stringResource(R.string.post_process_confirm_title)) },
        text = {
            Text(
                text = stringResource(R.string.post_process_countdown_message, rebootLabel),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Md3eTextButton(
                text = stringResource(R.string.post_process_execute),
                onClick = actions::onPostProcessNow,
            )
        },
        dismissButton = {
            Md3eTextButton(
                text = stringResource(R.string.cancel),
                onClick = actions::onCancelPostProcess,
            )
        },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
    )
}
