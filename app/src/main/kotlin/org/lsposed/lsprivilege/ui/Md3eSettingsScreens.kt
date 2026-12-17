package org.lsposed.lsprivilege.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lsposed.lsprivilege.BuildConfig
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.domain.model.ProfileConfig
import org.lsposed.lsprivilege.domain.model.ProfileFieldNode
import org.lsposed.lsprivilege.domain.model.ThemeMode
import org.lsposed.lsprivilege.domain.model.UiStyle
import org.lsposed.lsprivilege.domain.model.UserProfileFile

@Composable
private fun Md3eSubpageScaffold(
    title: String,
    onBack: () -> Unit,
    content: LazyListScope.() -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    Md3eTopBarBackButton(onClick = onBack)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = md3ePagePadding(paddingValues),
            verticalArrangement = Arrangement.spacedBy(Md3eSpacing.md),
            content = content,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Md3eAdvancedScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    Md3eSubpageScaffold(
        title = stringResource(R.string.advanced_settings),
        onBack = actions::onCloseAdvanced,
    ) {
        item(key = "testing") {
            Md3eSection(stringResource(R.string.testing_section)) {
                Md3eGroup {
                    item {
                        Md3eSwitchRow(
                            title = stringResource(R.string.force_attack_test_label),
                            summary = stringResource(R.string.force_attack_test_summary),
                            checked = state.forceAttackTestEnabled,
                            onCheckedChange = actions::onForceAttackTestChanged,
                            leadingIcon = Icons.Rounded.Science,
                        )
                    }
                    item {
                        Md3eSwitchRow(
                            title = stringResource(R.string.force_post_process_label),
                            summary = stringResource(R.string.force_post_process_summary),
                            checked = state.forcePostProcessEnabled,
                            onCheckedChange = actions::onForcePostProcessChanged,
                            leadingIcon = Icons.Rounded.RestartAlt,
                        )
                    }
                }
            }
        }
        item(key = "configuration") {
            Md3eSection(stringResource(R.string.configuration_section)) {
                Md3eGroup {
                    item {
                        Md3eChevronRow(
                            title = stringResource(R.string.parameters),
                            summary = stringResource(R.string.parameters_summary),
                            leadingIcon = Icons.Rounded.Tune,
                            onClick = actions::onOpenParameters,
                        )
                    }
                }
            }
        }
        item(key = "debugging") {
            Md3eSection(stringResource(R.string.debugging_section)) {
                Md3eGroup {
                    item {
                        Md3eSwitchRow(
                            title = stringResource(R.string.debug_export_log),
                            summary = stringResource(R.string.debug_export_log_summary),
                            checked = state.debugExportEnabled,
                            onCheckedChange = actions::onDebugExportChanged,
                            leadingIcon = Icons.Rounded.BugReport,
                        )
                    }
                    if (state.debugExportEnabled) {
                        item {
                            Md3eChevronRow(
                                title = stringResource(R.string.debug_export_location),
                                summary = state.debugExportLocation,
                                leadingIcon = Icons.Rounded.Folder,
                                onClick = actions::onDebugExportLocationPick,
                            )
                        }
                        item {
                            Md3eSwitchRow(
                                title = stringResource(R.string.debug_kernel_log),
                                summary = stringResource(R.string.debug_kernel_log_summary),
                                checked = state.debugKernelLogEnabled,
                                onCheckedChange = actions::onDebugKernelLogChanged,
                                leadingIcon = Icons.Rounded.Terminal,
                            )
                        }
                    }
                    if (!BuildConfig.DEBUG) {
                        item {
                            Text(
                                text = stringResource(R.string.debug_build_hint),
                                modifier = Modifier.padding(
                                    horizontal = Md3eSpacing.md,
                                    vertical = Md3eSpacing.sm,
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item(key = "appearance") {
            Md3eSection(stringResource(R.string.appearance_section)) {
                Md3eGroup {
                    item {
                        Md3eDropdownRow(
                            title = stringResource(R.string.ui_style_label),
                            items = UiStyle.entries.map { uiStyleLabel(it) },
                            selectedIndex = UiStyle.entries.indexOf(state.uiStyle),
                            onSelectedIndexChange = {
                                actions.onUiStyleChanged(UiStyle.entries[it])
                            },
                            leadingIcon = Icons.Rounded.Palette,
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = Md3eSpacing.md,
                                vertical = Md3eSpacing.sm,
                            ),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.theme_mode_label),
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(Md3eSpacing.xs))
                                val modes = ThemeMode.entries
                                SingleChoiceSegmentedButtonRow(
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    modes.forEachIndexed { index, mode ->
                                        SegmentedButton(
                                            selected = state.themeMode == mode,
                                            onClick = { actions.onThemeModeChanged(mode) },
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index,
                                                modes.size,
                                            ),
                                            label = {
                                                Text(
                                                    text = themeModeLabel(mode),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Md3eSwitchRow(
                            title = stringResource(R.string.dynamic_color_label),
                            checked = state.dynamicColorEnabled,
                            onCheckedChange = actions::onDynamicColorChanged,
                            enabled = isDynamicColorSupported,
                            leadingIcon = Icons.Rounded.ColorLens,
                        )
                    }
                }
            }
        }
        item(key = "about") {
            Md3eGroup {
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.about),
                        summary = stringResource(R.string.about_summary),
                        leadingIcon = Icons.Rounded.Info,
                        onClick = actions::onShowAbout,
                    )
                }
            }
        }
    }
}

@Composable
internal fun Md3eParameterScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    val uriHandler = LocalUriHandler.current
    Md3eSubpageScaffold(
        title = stringResource(R.string.parameters),
        onBack = actions::onCloseParameters,
    ) {
        item(key = "loaded") {
            Md3eBanner(
                text = if (!state.executionHasProfile) {
                    stringResource(R.string.profile_not_loaded)
                } else {
                    state.activeUserProfile?.let { profile ->
                        stringResource(R.string.loaded_user_profile, profile)
                    } ?: stringResource(
                        R.string.builtin_profile_label,
                        state.activeBuiltinProfile ?: stringResource(R.string.load_builtin_auto),
                    )
                },
            )
        }
        item(key = "navigation") {
            Md3eGroup {
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.load_config_title),
                        summary = stringResource(R.string.load_config_summary),
                        leadingIcon = Icons.Rounded.FileOpen,
                        onClick = actions::onOpenLoadConfig,
                    )
                }
                if (state.executionHasProfile) {
                    item {
                        Md3eChevronRow(
                            title = stringResource(R.string.edit_loaded_profile),
                            summary = stringResource(R.string.override_summary),
                            leadingIcon = Icons.Rounded.Tune,
                            onClick = actions::onOpenProfileOverrides,
                        )
                    }
                }
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.profile_docs),
                        summary = stringResource(R.string.profile_docs_summary),
                        leadingIcon = Icons.AutoMirrored.Rounded.MenuBook,
                        onClick = { uriHandler.openUri(profileDocsUrl()) },
                    )
                }
            }
        }
        if (state.executionHasProfile) {
            item(key = "actions") {
                Md3eTonalButton(
                    text = stringResource(R.string.override_export),
                    onClick = actions::onExportProfile,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun Md3eLoadConfigScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    Md3eSubpageScaffold(
        title = stringResource(R.string.load_config_title),
        onBack = actions::onCloseLoadConfig,
    ) {
        item(key = "imports") {
            Md3eGroup {
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.action_import_offsets_conf),
                        leadingIcon = Icons.Rounded.FileOpen,
                        onClick = actions::onImportOffsetsHocon,
                    )
                }
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.action_import_offsets_json),
                        leadingIcon = Icons.Rounded.Code,
                        onClick = actions::onImportOffsetsJson,
                    )
                }
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.action_parse_ota),
                        leadingIcon = Icons.Rounded.CloudDownload,
                        onClick = actions::onParseOta,
                    )
                }
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.action_parse),
                        leadingIcon = Icons.Rounded.Image,
                        onClick = actions::onParseImage,
                    )
                }
            }
        }
        item(key = "builtin") {
            Md3eGroup {
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.load_builtin_profile),
                        summary = stringResource(R.string.load_builtin_summary),
                        leadingIcon = Icons.Rounded.Inventory2,
                        trailingContent = if (state.executionHasProfile &&
                            state.activeUserProfile == null
                        ) {
                            {
                                Text(
                                    text = stringResource(R.string.user_profile_loaded_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        } else {
                            null
                        },
                        onClick = actions::onOpenBuiltinProfiles,
                    )
                }
            }
        }
        if (state.userProfiles.isEmpty()) {
            item(key = "user-empty") {
                Md3eSection(stringResource(R.string.user_profiles_title)) {
                    Md3eBanner(text = stringResource(R.string.user_profiles_empty))
                }
            }
        } else {
            item(key = "user-title") {
                Md3eSectionTitle(stringResource(R.string.user_profiles_title))
            }
            items(state.userProfiles, key = { it.name }) { profile ->
                Md3eUserProfileCard(
                    profile = profile,
                    loaded = state.executionHasProfile &&
                        profile.name == state.activeUserProfile,
                    onClick = { actions.onOpenUserProfileDetail(profile.name) },
                )
            }
        }
        item(key = "bottom-space") {
            Spacer(Modifier.height(Md3eSpacing.lg).navigationBarsPadding())
        }
    }
}

@Composable
private fun Md3eUserProfileCard(
    profile: UserProfileFile,
    loaded: Boolean,
    onClick: () -> Unit,
) {
    val status = if (profile.parseError) {
        stringResource(R.string.user_profile_parse_error)
    } else {
        releaseSummary(profile.releases)
    }
    val metadata = stringResource(
        R.string.user_profile_meta,
        formatFileSize(profile.sizeBytes),
        formatProfileTime(profile.importedAt),
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceBright,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Md3eSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "$status\n$metadata",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "v${profile.version}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (profile.version == 1) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (loaded) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.user_profile_loaded_badge),
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .padding(top = Md3eSpacing.xxs)
                            .size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun Md3eUserProfileDetailScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
    name: String,
) {
    val profile = state.userProfiles.firstOrNull { it.name == name }
    val loaded = state.executionHasProfile && name == state.activeUserProfile
    Md3eSubpageScaffold(
        title = stringResource(R.string.user_profile_detail),
        onBack = actions::onCloseUserProfileDetail,
    ) {
        item(key = "info") {
            val details = if (profile == null) {
                ""
            } else {
                buildList {
                    add(
                        if (profile.parseError) {
                            stringResource(R.string.user_profile_parse_error)
                        } else {
                            releaseSummary(profile.releases)
                        },
                    )
                    add(
                        stringResource(
                            R.string.user_profile_meta,
                            formatFileSize(profile.sizeBytes),
                            formatProfileTime(profile.importedAt),
                        ),
                    )
                    add(stringResource(R.string.user_profile_version, profile.version))
                    if (loaded) add(stringResource(R.string.user_profile_loaded_badge))
                }.joinToString("\n")
            }
            Md3eBanner(
                title = profile?.name ?: name,
                text = details,
                warning = profile?.parseError == true,
            )
        }
        if (profile != null) {
            item(key = "load") {
                if (loaded) {
                    Md3eOutlinedButton(
                        text = stringResource(R.string.user_profile_unload),
                        onClick = actions::onUnloadUserProfile,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Md3eFilledButton(
                        text = stringResource(R.string.user_profile_load),
                        onClick = { actions.onLoadUserProfile(profile.name) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (profile.version == 1) {
                item(key = "legacy-notice") {
                    Md3eBanner(text = stringResource(R.string.user_profile_legacy_notice))
                }
                item(key = "convert") {
                    Md3eTonalButton(
                        text = stringResource(R.string.user_profile_convert),
                        onClick = { actions.onConvertUserProfile(profile.name) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                item(key = "edit") {
                    Md3eGroup {
                        item {
                            Md3eChevronRow(
                                title = stringResource(R.string.user_profile_edit),
                                leadingIcon = Icons.Rounded.Edit,
                                onClick = { actions.onEditUserProfile(profile.name) },
                            )
                        }
                    }
                }
            }
            item(key = "export") {
                Md3eOutlinedButton(
                    text = stringResource(R.string.user_profile_export),
                    onClick = { actions.onUserProfileExport(profile.name) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "rename") {
                Md3eOutlinedButton(
                    text = stringResource(R.string.user_profile_rename),
                    onClick = { actions.onUserProfileRename(profile.name) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "delete") {
                Md3eTextButton(
                    text = stringResource(R.string.user_profile_delete),
                    onClick = { actions.onUserProfileDelete(profile.name) },
                    modifier = Modifier.fillMaxWidth(),
                    destructive = true,
                )
            }
        }
    }
    val deleteTarget = state.userProfileDeleteTarget
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = actions::onUserProfileDeleteDismiss,
            title = { Text(stringResource(R.string.user_profile_delete_title)) },
            text = {
                Text(
                    text = stringResource(R.string.user_profile_delete_message, deleteTarget),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Md3eTextButton(
                    text = stringResource(R.string.user_profile_delete),
                    onClick = actions::onUserProfileDeleteConfirm,
                    destructive = true,
                )
            },
            dismissButton = {
                Md3eTextButton(
                    text = stringResource(R.string.cancel),
                    onClick = actions::onUserProfileDeleteDismiss,
                )
            },
            shape = MaterialTheme.shapes.extraLarge,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
        )
    }
}

@Composable
internal fun Md3eBuiltinProfileScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    Md3eSubpageScaffold(
        title = stringResource(R.string.load_builtin_profile),
        onBack = actions::onCloseBuiltinProfiles,
    ) {
        item(key = "local-kernel") {
            Md3eBanner(text = stringResource(R.string.local_kernel, state.kernelRelease))
        }
        if (state.activeBuiltinProfile == null && state.activeUserProfile == null &&
            !state.executionHasProfile
        ) {
            item(key = "auto-no-match") {
                Md3eBanner(text = stringResource(R.string.builtin_auto_no_match), warning = true)
            }
        }
        item(key = "immutable-notice") {
            Md3eBanner(text = stringResource(R.string.builtin_immutable_notice))
        }
        item(key = "auto") {
            Md3eGroup(modifier = Modifier.selectableGroup()) {
                item {
                    Md3eRadioRow(
                        title = stringResource(R.string.load_builtin_auto),
                        selected = state.activeUserProfile == null &&
                            state.activeBuiltinProfile == null,
                        onClick = { actions.onSelectBuiltinProfile(null) },
                    )
                }
            }
        }
        if (state.builtinTemplates.isNotEmpty()) {
            item(key = "templates") {
                Md3eSection(stringResource(R.string.templates_section)) {
                    Md3eGroup(modifier = Modifier.selectableGroup()) {
                        state.builtinTemplates.forEach { release ->
                            item {
                                Md3eRadioRow(
                                    title = release,
                                    selected = state.activeUserProfile == null &&
                                        state.activeBuiltinProfile == release,
                                    onClick = { actions.onSelectBuiltinProfile(release) },
                                )
                            }
                        }
                    }
                }
            }
        }
        if (state.builtinProfiles.isNotEmpty()) {
            item(key = "kernels") {
                Md3eSection(stringResource(R.string.kernels_section)) {
                    Md3eGroup(modifier = Modifier.selectableGroup()) {
                        state.builtinProfiles.forEach { release ->
                            item {
                                Md3eRadioRow(
                                    title = release,
                                    selected = state.activeUserProfile == null &&
                                        state.activeBuiltinProfile == release,
                                    onClick = { actions.onSelectBuiltinProfile(release) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Md3eExecutionEditor(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
    ) {
        for (field in state.executionFields) {
            val text = state.executionEditing[field.path] ?: field.value.toString()
            val invalid = isFieldInputInvalid(text) || field.path in state.profileInvalidPaths
            Md3eField(
                label = fieldLabel(field.path, field.path.substringAfterLast('.')),
                value = text,
                onValueChange = { value -> actions.onExecutionFieldChanged(field.path, value) },
                invalid = invalid,
                overridden = field.overridden,
            )
        }
    }
}

@Composable
internal fun Md3eProfileOverrideScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    Md3eSubpageScaffold(
        title = stringResource(R.string.override_title),
        onBack = actions::onCloseProfileOverrides,
    ) {
        item(key = "general-banner") {
            val source = buildList {
                add(
                    stringResource(
                        R.string.loaded_profile,
                        state.activeBuiltinProfile ?: state.executionRelease,
                    ),
                )
                if (state.activeBuiltinProfile != null) {
                    add(stringResource(R.string.target_kernel, state.executionRelease))
                }
                state.activeUserProfile?.let {
                    add(stringResource(R.string.loaded_user_profile, it))
                }
                state.editTargetName?.let {
                    add(stringResource(R.string.editing_profile, it))
                }
            }.joinToString("\n")
            Md3eBanner(text = source, warning = state.activeBuiltinProfile != null)
        }
        if (state.executionHasProfile) {
            item(key = "fields") {
                Md3eExecutionEditor(state = state, actions = actions)
            }
        }
        item(key = "advanced") {
            Md3eGroup {
                item {
                    Md3eChevronRow(
                        title = stringResource(R.string.debug_profile_override),
                        summary = stringResource(R.string.debug_profile_override_summary),
                        leadingIcon = Icons.Rounded.Tune,
                        onClick = actions::onOpenAdvancedOverrides,
                    )
                }
            }
        }
        item(key = "save-hint") {
            if (state.editTargetName == null) {
                Md3eBanner(text = stringResource(R.string.builtin_edit_save_hint), warning = true)
            }
        }
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(Md3eSpacing.sm)) {
                Md3eFilledButton(
                    text = stringResource(R.string.profile_save),
                    onClick = actions::onSaveProfileEdits,
                    enabled = state.editTargetName != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                Md3eOutlinedButton(
                    text = stringResource(R.string.profile_save_as),
                    onClick = actions::onSaveProfileAs,
                    modifier = Modifier.fillMaxWidth(),
                )
                Md3eOutlinedButton(
                    text = stringResource(R.string.override_export),
                    onClick = actions::onExportProfileEdits,
                    modifier = Modifier.fillMaxWidth(),
                )
                Md3eTextButton(
                    text = stringResource(R.string.profile_revert),
                    onClick = actions::onRevertProfileEdits,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun Md3eAdvancedOverrideScreen(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
) {
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    Md3eSubpageScaffold(
        title = stringResource(R.string.debug_profile_override),
        onBack = actions::onCloseAdvancedOverrides,
    ) {
        item(key = "warning") {
            Md3eBanner(
                text = stringResource(R.string.debug_profile_override_warning),
                warning = true,
            )
        }
        item(key = "route") {
            val routeItems = listOf(stringResource(R.string.route_auto)) + ProfileConfig.Routes
            val fallbackItems = listOf(stringResource(R.string.fallback_none)) + ProfileConfig.Routes
            Md3eGroup {
                item {
                    Md3eDropdownRow(
                        title = stringResource(R.string.route_label),
                        items = routeItems,
                        selectedIndex = ProfileConfig.Routes.indexOf(state.profileRoute) + 1,
                        onSelectedIndexChange = actions::onRouteChanged,
                    )
                }
                item {
                    Md3eDropdownRow(
                        title = stringResource(R.string.fallback_label),
                        items = fallbackItems,
                        selectedIndex = ProfileConfig.Routes.indexOf(state.profileFallback) + 1,
                        onSelectedIndexChange = actions::onFallbackChanged,
                    )
                }
            }
        }
        item(key = "release") {
            val source = buildList {
                add(
                    stringResource(
                        R.string.loaded_profile,
                        state.activeBuiltinProfile ?: state.profileOverrideRelease,
                    ),
                )
                if (state.activeBuiltinProfile != null) {
                    add(stringResource(R.string.target_kernel, state.profileOverrideRelease))
                }
                state.activeUserProfile?.let {
                    add(stringResource(R.string.loaded_user_profile, it))
                }
            }.joinToString("\n")
            Md3eBanner(text = source, warning = state.activeBuiltinProfile != null)
        }
        item(key = "tree") {
            Column(verticalArrangement = Arrangement.spacedBy(Md3eSpacing.sm)) {
                Md3eProfileTree(
                    nodes = state.profileOverrideRoots,
                    depth = 0,
                    editing = state.profileOverrideEditing,
                    invalidPaths = state.profileInvalidPaths,
                    expanded = expanded,
                    onToggle = { path, value -> expanded[path] = value },
                    onValueChange = actions::onProfileOverrideChanged,
                )
            }
        }
        item(key = "actions") {
            Md3eOutlinedButton(
                text = stringResource(R.string.profile_revert),
                onClick = actions::onRevertProfileEdits,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Md3eProfileTree(
    nodes: List<ProfileFieldNode>,
    depth: Int,
    editing: Map<String, String>,
    invalidPaths: Set<String>,
    expanded: MutableMap<String, Boolean>,
    onToggle: (String, Boolean) -> Unit,
    onValueChange: (String, String) -> Unit,
) {
    nodes.forEach { node ->
        val indent = Modifier.padding(start = (depth * 12).dp)
        if (node.isGroup) {
            val isExpanded = expanded[node.path] ?: false
            val arrowRotation by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "md3e-group-arrow",
            )
            Column(modifier = indent.fillMaxWidth()) {
                Surface(
                    onClick = { onToggle(node.path, !isExpanded) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceBright,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Md3eSpacing.md, vertical = Md3eSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = node.name,
                            modifier = Modifier.weight(1f),
                            style = if (depth == 0) {
                                MaterialTheme.typography.titleMediumEmphasized
                            } else {
                                MaterialTheme.typography.titleSmallEmphasized
                            },
                            color = if (node.overridden) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(arrowRotation),
                        )
                    }
                }
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    ),
                    exit = shrinkVertically(
                        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(top = Md3eSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Md3eSpacing.xs),
                    ) {
                        Md3eProfileTree(
                            nodes = node.children,
                            depth = depth + 1,
                            editing = editing,
                            invalidPaths = invalidPaths,
                            expanded = expanded,
                            onToggle = onToggle,
                            onValueChange = onValueChange,
                        )
                    }
                }
            }
        } else {
            val text = editing[node.path].orEmpty()
            val invalid = isFieldInputInvalid(text) || node.path in invalidPaths
            Md3eField(
                label = fieldLabel(node.path, node.name),
                value = text,
                onValueChange = { value -> onValueChange(node.path, value) },
                invalid = invalid,
                overridden = node.overridden,
                modifier = indent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Md3eAboutScreen(onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val uriHandler = LocalUriHandler.current
    val projectLinks = aboutProjectLinks()
    val originLinks = aboutOriginLinks()
    val licenseLinks = aboutLicenseLinks()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.about)) },
                navigationIcon = {
                    Md3eTopBarBackButton(onClick = onBack)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = md3ePagePadding(paddingValues, top = 0.dp, bottom = 0.dp),
            verticalArrangement = Arrangement.spacedBy(Md3eSpacing.md),
        ) {
            item(key = "hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = Md3eSpacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        modifier = Modifier.size(80.dp),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = colorResource(R.color.launcher_icon_background),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher_foreground),
                                contentDescription = null,
                                modifier = Modifier.requiredSize(120.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        modifier = Modifier.padding(top = Md3eSpacing.sm),
                        style = MaterialTheme.typography.headlineMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        modifier = Modifier.padding(top = Md3eSpacing.xxs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "project") {
                Md3eSection(stringResource(R.string.about_project)) {
                    Md3eAboutLinks(projectLinks, uriHandler::openUri)
                }
            }
            item(key = "origins") {
                Md3eSection(stringResource(R.string.about_origins)) {
                    Md3eAboutLinks(originLinks, uriHandler::openUri)
                }
            }
            item(key = "licenses") {
                Md3eSection(stringResource(R.string.about_open_source)) {
                    Md3eAboutLinks(licenseLinks, uriHandler::openUri)
                }
            }
            item(key = "copyright") {
                Text(
                    text = stringResource(R.string.opensource_info),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Md3eSpacing.lg, vertical = Md3eSpacing.md),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item(key = "bottom-space") {
                Spacer(Modifier.height(Md3eSpacing.lg).navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun Md3eAboutLinks(
    links: List<AboutLink>,
    onOpen: (String) -> Unit,
) {
    Md3eGroup {
        links.forEach { link ->
            item {
                Md3eChevronRow(
                    title = link.title,
                    summary = link.summary,
                    summaryStyle = MaterialTheme.typography.bodySmall,
                    onClick = { onOpen(link.url) },
                )
            }
        }
    }
}
