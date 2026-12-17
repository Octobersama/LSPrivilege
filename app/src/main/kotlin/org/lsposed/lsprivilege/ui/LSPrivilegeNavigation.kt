package org.lsposed.lsprivilege.ui

import top.yukonga.miuix.kmp.nav.core.NavKey

/** Fixed hierarchy used when a screen is opened from its normal parent. */
internal fun navigationPathFor(screen: LSPrivilegeScreen): List<LSPrivilegeScreen> = when (screen) {
    LSPrivilegeScreen.Main -> listOf(LSPrivilegeScreen.Main)
    LSPrivilegeScreen.Advanced -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
    )

    LSPrivilegeScreen.About -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
        LSPrivilegeScreen.About,
    )

    LSPrivilegeScreen.Parameters -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
        LSPrivilegeScreen.Parameters,
    )

    LSPrivilegeScreen.LoadConfig -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
        LSPrivilegeScreen.Parameters,
        LSPrivilegeScreen.LoadConfig,
    )

    LSPrivilegeScreen.Builtin -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
        LSPrivilegeScreen.Parameters,
        LSPrivilegeScreen.LoadConfig,
        LSPrivilegeScreen.Builtin,
    )

    is LSPrivilegeScreen.UserProfileDetail -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
        LSPrivilegeScreen.Parameters,
        LSPrivilegeScreen.LoadConfig,
        screen,
    )

    LSPrivilegeScreen.ProfileOverride -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
        LSPrivilegeScreen.Parameters,
        LSPrivilegeScreen.ProfileOverride,
    )

    LSPrivilegeScreen.AdvancedOverride -> listOf(
        LSPrivilegeScreen.Main,
        LSPrivilegeScreen.Advanced,
        LSPrivilegeScreen.Parameters,
        LSPrivilegeScreen.ProfileOverride,
        LSPrivilegeScreen.AdvancedOverride,
    )
}

/** The screen stack is the single navigation authority. */
internal fun navigationPath(state: LSPrivilegeUiState): List<LSPrivilegeScreen> = state.navigation

/** Removes [screen] and everything above it. */
internal fun navigationPathAfterClosing(
    current: List<LSPrivilegeScreen>,
    screen: LSPrivilegeScreen,
): List<LSPrivilegeScreen> = when (screen) {
    LSPrivilegeScreen.Main -> current
    is LSPrivilegeScreen.UserProfileDetail -> current.takeWhile { it !is LSPrivilegeScreen.UserProfileDetail }
    else -> current.takeWhile { it != screen }
}

/**
 * Opens ProfileOverride from Parameters, or keeps LoadConfig/UserProfileDetail
 * when the editor was requested from a stored profile detail.
 */
internal fun navigationPathForProfileOverride(
    current: List<LSPrivilegeScreen>,
    fromDetail: Boolean,
): List<LSPrivilegeScreen> {
    val base = if (fromDetail && current.any { it is LSPrivilegeScreen.UserProfileDetail }) {
        current.takeWhile {
            it != LSPrivilegeScreen.ProfileOverride && it != LSPrivilegeScreen.Builtin
        }
    } else {
        navigationPathFor(LSPrivilegeScreen.Parameters)
    }
    return base.filterNot {
        it == LSPrivilegeScreen.ProfileOverride || it == LSPrivilegeScreen.AdvancedOverride
    } + LSPrivilegeScreen.ProfileOverride
}

/**
 * Applies a completed edit-session navigation only when the user is still on
 * the screen path that started the session. A delayed IO completion must not
 * pull the user back from Main or About.
 */
internal fun navigationPathAfterEditSessionReady(
    current: List<LSPrivilegeScreen>,
    origin: List<LSPrivilegeScreen>,
    fromDetail: Boolean,
): List<LSPrivilegeScreen> =
    if (current == origin) {
        navigationPathForProfileOverride(current, fromDetail)
    } else {
        current
    }

/** Opens AdvancedOverride from the current ProfileOverride path. */
internal fun navigationPathForAdvancedOverride(
    current: List<LSPrivilegeScreen>,
): List<LSPrivilegeScreen> =
    current.takeWhile { it != LSPrivilegeScreen.AdvancedOverride } + LSPrivilegeScreen.AdvancedOverride

/** Replaces the named detail entry after a profile rename. */
internal fun navigationPathWithRenamedDetail(
    current: List<LSPrivilegeScreen>,
    oldName: String,
    newName: String,
): List<LSPrivilegeScreen> = current.map { screen ->
    if (screen is LSPrivilegeScreen.UserProfileDetail && screen.name == oldName) {
        LSPrivilegeScreen.UserProfileDetail(newName)
    } else {
        screen
    }
}

/** Drops a detail entry after delete or close. */
internal fun navigationPathWithoutDetail(
    current: List<LSPrivilegeScreen>,
    name: String? = null,
): List<LSPrivilegeScreen> = current.filterNot { screen ->
    screen is LSPrivilegeScreen.UserProfileDetail && (name == null || screen.name == name)
}

internal fun syncNavigationPath(
    backStack: MutableList<NavKey>,
    desired: List<LSPrivilegeScreen>,
) {
    var common = 0
    while (common < backStack.size && common < desired.size &&
        backStack[common] == desired[common]
    ) {
        common++
    }
    while (backStack.size > common) backStack.removeAt(backStack.lastIndex)
    backStack.addAll(desired.drop(common))
}

internal fun closeScreen(screen: LSPrivilegeScreen, actions: LSPrivilegeActions) {
    when (screen) {
        LSPrivilegeScreen.Main -> Unit
        LSPrivilegeScreen.Advanced -> actions.onCloseAdvanced()
        LSPrivilegeScreen.About -> actions.onCloseAbout()
        LSPrivilegeScreen.Parameters -> actions.onCloseParameters()
        LSPrivilegeScreen.LoadConfig -> actions.onCloseLoadConfig()
        LSPrivilegeScreen.Builtin -> actions.onCloseBuiltinProfiles()
        is LSPrivilegeScreen.UserProfileDetail -> actions.onCloseUserProfileDetail()
        LSPrivilegeScreen.ProfileOverride -> actions.onCloseProfileOverrides()
        LSPrivilegeScreen.AdvancedOverride -> actions.onCloseAdvancedOverrides()
    }
}

/**
 * Syncs the back stack from the state immediately after a navigation action.
 * The ViewModel remains the owner of the path; this only removes the
 * composition/effect hop for actions that update state synchronously.
 */
internal class LSPrivilegeNavigationActions(
    private val delegate: LSPrivilegeActions,
    private val backStack: MutableList<NavKey>,
    private val currentState: () -> LSPrivilegeUiState,
) : LSPrivilegeActions by delegate {
    override fun onOpenAdvanced() = syncAfter(delegate::onOpenAdvanced)

    override fun onCloseAdvanced() = syncAfter(delegate::onCloseAdvanced)

    override fun onOpenParameters() = syncAfter(delegate::onOpenParameters)

    override fun onCloseParameters() = syncAfter(delegate::onCloseParameters)

    override fun onOpenLoadConfig() = syncAfter(delegate::onOpenLoadConfig)

    override fun onCloseLoadConfig() = syncAfter(delegate::onCloseLoadConfig)

    override fun onOpenBuiltinProfiles() = syncAfter(delegate::onOpenBuiltinProfiles)

    override fun onCloseBuiltinProfiles() = syncAfter(delegate::onCloseBuiltinProfiles)

    override fun onOpenUserProfileDetail(name: String) =
        syncAfter { delegate.onOpenUserProfileDetail(name) }

    override fun onCloseUserProfileDetail() = syncAfter(delegate::onCloseUserProfileDetail)

    override fun onOpenProfileOverrides() = syncAfter(delegate::onOpenProfileOverrides)

    override fun onCloseProfileOverrides() = syncAfter(delegate::onCloseProfileOverrides)

    override fun onOpenAdvancedOverrides() = syncAfter(delegate::onOpenAdvancedOverrides)

    override fun onCloseAdvancedOverrides() = syncAfter(delegate::onCloseAdvancedOverrides)

    override fun onShowAbout() = syncAfter(delegate::onShowAbout)

    override fun onCloseAbout() = syncAfter(delegate::onCloseAbout)

    private inline fun syncAfter(action: () -> Unit) {
        action()
        syncNavigationPath(backStack, navigationPath(currentState()))
    }
}