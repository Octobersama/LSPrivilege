package org.lsposed.lsprivilege.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

@Composable
internal fun Md3ePrivilegeApp(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
    currentState: () -> LSPrivilegeUiState,
    darkTheme: Boolean,
) {
    Md3eTheme(darkTheme = darkTheme, dynamicColorEnabled = state.dynamicColorEnabled) {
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
            LSPrivilegeNavHost(
                state = state,
                actions = actions,
                currentState = currentState,
                effects = navEffects,
                transition = Md3eNavTransition,
                modifier = Modifier.fillMaxSize(),
            ) { screen, syncActions ->
                Md3eScreenContent(screen, state, syncActions)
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