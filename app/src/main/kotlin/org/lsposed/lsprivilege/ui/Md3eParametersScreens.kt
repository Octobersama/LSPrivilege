@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.domain.model.UserProfileFile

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
                item(key = "loadConfig") {
                    Md3eChevronRow(
                        title = stringResource(R.string.load_config_title),
                        summary = stringResource(R.string.load_config_summary),
                        leadingIcon = Icons.Rounded.FileOpen,
                        onClick = actions::onOpenLoadConfig,
                    )
                }
                if (state.executionHasProfile) {
                    item(key = "editProfile") {
                        Md3eChevronRow(
                            title = stringResource(R.string.edit_loaded_profile),
                            summary = stringResource(R.string.override_summary),
                            leadingIcon = Icons.Rounded.Tune,
                            onClick = actions::onOpenProfileOverrides,
                        )
                    }
                }
                item(key = "docs") {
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
                item(key = "importHocon") {
                    Md3eChevronRow(
                        title = stringResource(R.string.action_import_offsets_conf),
                        leadingIcon = Icons.Rounded.FileOpen,
                        onClick = actions::onImportOffsetsHocon,
                    )
                }
                item(key = "importJson") {
                    Md3eChevronRow(
                        title = stringResource(R.string.action_import_offsets_json),
                        leadingIcon = Icons.Rounded.Code,
                        onClick = actions::onImportOffsetsJson,
                    )
                }
                item(key = "parseOta") {
                    Md3eChevronRow(
                        title = stringResource(R.string.action_parse_ota),
                        leadingIcon = Icons.Rounded.CloudDownload,
                        onClick = actions::onParseOta,
                    )
                }
                item(key = "parseImage") {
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
                item(key = "builtinProfile") {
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
                        item(key = "editProfile") {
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
        Md3eDialogSheet(
            title = stringResource(R.string.user_profile_delete_title),
            onDismissRequest = actions::onUserProfileDeleteDismiss,
        ) {
            Text(
                text = stringResource(R.string.user_profile_delete_message, deleteTarget),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Md3eSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(Md3eSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Md3eTextButton(
                    text = stringResource(R.string.cancel),
                    onClick = actions::onUserProfileDeleteDismiss,
                    modifier = Modifier.weight(1f),
                )
                Md3eTextButton(
                    text = stringResource(R.string.user_profile_delete),
                    onClick = actions::onUserProfileDeleteConfirm,
                    modifier = Modifier.weight(1f),
                    destructive = true,
                )
            }
        }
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
                item(key = "auto") {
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
                            item(key = release) {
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
                            item(key = release) {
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

