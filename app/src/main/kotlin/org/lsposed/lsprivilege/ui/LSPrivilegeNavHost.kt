package org.lsposed.lsprivilege.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.navBackStackOf
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransition

/**
 * Shared state-driven navigation host. Both frontends supply only their visual
 * transition/effects and screen content; the entry list, back handling and
 * state synchronization stay identical.
 */
@Composable
internal fun LSPrivilegeNavHost(
    state: LSPrivilegeUiState,
    actions: LSPrivilegeActions,
    currentState: () -> LSPrivilegeUiState,
    effects: NavDisplayEffects,
    transition: NavTransition,
    modifier: Modifier = Modifier,
    content: @Composable (LSPrivilegeScreen, LSPrivilegeActions) -> Unit,
) {
    val desiredPath = navigationPath(state)
    val backStack = remember {
        navBackStackOf(LSPrivilegeScreen.Main).apply { addAll(desiredPath.drop(1)) }
    }
    val syncActions = remember(actions, backStack, currentState) {
        LSPrivilegeNavigationActions(actions, backStack, currentState)
    }
    SideEffect { syncNavigationPath(backStack, desiredPath) }
    val swipeBack = if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        NavSwipeDirection.RightToLeft
    } else {
        NavSwipeDirection.LeftToRight
    }
    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        transition = transition,
        effects = effects,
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
            content(LSPrivilegeScreen.Main, syncActions)
        }
        entry<LSPrivilegeScreen.Advanced>(swipeDismiss = swipeBack) {
            content(LSPrivilegeScreen.Advanced, syncActions)
        }
        entry<LSPrivilegeScreen.About>(swipeDismiss = swipeBack) {
            content(LSPrivilegeScreen.About, syncActions)
        }
        entry<LSPrivilegeScreen.Parameters>(swipeDismiss = swipeBack) {
            content(LSPrivilegeScreen.Parameters, syncActions)
        }
        entry<LSPrivilegeScreen.LoadConfig>(swipeDismiss = swipeBack) {
            content(LSPrivilegeScreen.LoadConfig, syncActions)
        }
        entry<LSPrivilegeScreen.Builtin>(swipeDismiss = swipeBack) {
            content(LSPrivilegeScreen.Builtin, syncActions)
        }
        entry<LSPrivilegeScreen.UserProfileDetail>(swipeDismiss = swipeBack) { screen ->
            content(screen, syncActions)
        }
        entry<LSPrivilegeScreen.ProfileOverride>(swipeDismiss = swipeBack) {
            content(LSPrivilegeScreen.ProfileOverride, syncActions)
        }
        entry<LSPrivilegeScreen.AdvancedOverride>(swipeDismiss = swipeBack) {
            content(LSPrivilegeScreen.AdvancedOverride, syncActions)
        }
    }
}