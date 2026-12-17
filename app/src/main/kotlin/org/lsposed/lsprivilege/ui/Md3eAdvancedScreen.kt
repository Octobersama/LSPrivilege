@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.lsposed.lsprivilege.BuildConfig
import org.lsposed.lsprivilege.R
import org.lsposed.lsprivilege.domain.model.ThemeMode
import org.lsposed.lsprivilege.domain.model.UiStyle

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
                    item(key = "forceAttackTest") {
                        Md3eSwitchRow(
                            title = stringResource(R.string.force_attack_test_label),
                            summary = stringResource(R.string.force_attack_test_summary),
                            checked = state.forceAttackTestEnabled,
                            onCheckedChange = actions::onForceAttackTestChanged,
                            leadingIcon = Icons.Rounded.Science,
                        )
                    }
                    item(key = "forcePostProcess") {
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
                    item(key = "parameters") {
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
                    item(key = "debugExport") {
                        Md3eSwitchRow(
                            title = stringResource(R.string.debug_export_log),
                            summary = stringResource(R.string.debug_export_log_summary),
                            checked = state.debugExportEnabled,
                            onCheckedChange = actions::onDebugExportChanged,
                            leadingIcon = Icons.Rounded.BugReport,
                        )
                    }
                    if (state.debugExportEnabled) {
                        item(key = "debugExportLocation") {
                            Md3eChevronRow(
                                title = stringResource(R.string.debug_export_location),
                                summary = state.debugExportLocation,
                                leadingIcon = Icons.Rounded.Folder,
                                onClick = actions::onDebugExportLocationPick,
                            )
                        }
                        item(key = "debugKernelLog") {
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
                        item(key = "debugBuildHint") {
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
                    item(key = "uiStyle") {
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
                    item(key = "themeMode") {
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
                    item(key = "dynamicColor") {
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
                item(key = "about") {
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

