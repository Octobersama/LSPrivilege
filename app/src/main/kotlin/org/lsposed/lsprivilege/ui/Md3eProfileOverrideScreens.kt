@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.lsposed.lsprivilege.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.domain.model.ProfileConfig
import org.lsposed.lsprivilege.domain.model.ProfileFieldNode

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
private fun Md3eProfileSourceBanner(
    state: LSPrivilegeUiState,
    release: String,
    editingTarget: String? = null,
) {
    val source = buildList {
        add(
            stringResource(
                R.string.loaded_profile,
                state.activeBuiltinProfile ?: release,
            ),
        )
        if (state.activeBuiltinProfile != null) {
            add(stringResource(R.string.target_kernel, release))
        }
        state.activeUserProfile?.let {
            add(stringResource(R.string.loaded_user_profile, it))
        }
        editingTarget?.let {
            add(stringResource(R.string.editing_profile, it))
        }
    }.joinToString("\n")
    Md3eBanner(text = source, warning = state.activeBuiltinProfile != null)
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
            Md3eProfileSourceBanner(
                state = state,
                release = state.executionRelease,
                editingTarget = state.editTargetName,
            )
        }
        if (state.executionHasProfile) {
            item(key = "fields") {
                Md3eExecutionEditor(state = state, actions = actions)
            }
        }
        item(key = "advanced") {
            Md3eGroup {
                item(key = "advancedOverrides") {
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
                item(key = "route") {
                    Md3eDropdownRow(
                        title = stringResource(R.string.route_label),
                        items = routeItems,
                        selectedIndex = ProfileConfig.Routes.indexOf(state.profileRoute) + 1,
                        onSelectedIndexChange = actions::onRouteChanged,
                    )
                }
                item(key = "fallback") {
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
            Md3eProfileSourceBanner(state = state, release = state.profileOverrideRelease)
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

