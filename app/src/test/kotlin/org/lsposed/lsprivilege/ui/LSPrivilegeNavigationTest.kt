package org.lsposed.lsprivilege.ui

import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Test
import top.yukonga.miuix.kmp.nav.core.NavKey

class LSPrivilegeNavigationTest {
    @Test
    fun navigationPathForBuildsEachScreenHierarchy() {
        assertEquals(
            listOf(LSPrivilegeScreen.Main, LSPrivilegeScreen.Advanced),
            navigationPathFor(LSPrivilegeScreen.Advanced),
        )
        assertEquals(
            listOf(LSPrivilegeScreen.Main, LSPrivilegeScreen.Advanced, LSPrivilegeScreen.About),
            navigationPathFor(LSPrivilegeScreen.About),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
            ),
            navigationPathFor(LSPrivilegeScreen.Parameters),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
                LSPrivilegeScreen.LoadConfig,
            ),
            navigationPathFor(LSPrivilegeScreen.LoadConfig),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
                LSPrivilegeScreen.LoadConfig,
                LSPrivilegeScreen.Builtin,
            ),
            navigationPathFor(LSPrivilegeScreen.Builtin),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
                LSPrivilegeScreen.LoadConfig,
                LSPrivilegeScreen.UserProfileDetail("profile.conf"),
            ),
            navigationPathFor(LSPrivilegeScreen.UserProfileDetail("profile.conf")),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
                LSPrivilegeScreen.ProfileOverride,
            ),
            navigationPathFor(LSPrivilegeScreen.ProfileOverride),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
                LSPrivilegeScreen.ProfileOverride,
                LSPrivilegeScreen.AdvancedOverride,
            ),
            navigationPathFor(LSPrivilegeScreen.AdvancedOverride),
        )
    }

    @Test
    fun navigationPathUsesTheStateStack() {
        val state = LSPrivilegeUiState(
            navigation = listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
            ),
        )

        assertEquals(state.navigation, navigationPath(state))
    }

    @Test
    fun closingRemovesTheScreenAndEverythingAboveIt() {
        val full = listOf(
            LSPrivilegeScreen.Main,
            LSPrivilegeScreen.Advanced,
            LSPrivilegeScreen.Parameters,
            LSPrivilegeScreen.LoadConfig,
            LSPrivilegeScreen.UserProfileDetail("profile.conf"),
            LSPrivilegeScreen.ProfileOverride,
            LSPrivilegeScreen.AdvancedOverride,
        )

        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
                LSPrivilegeScreen.LoadConfig,
                LSPrivilegeScreen.UserProfileDetail("profile.conf"),
            ),
            navigationPathAfterClosing(full, LSPrivilegeScreen.ProfileOverride),
        )
        assertEquals(
            listOf(LSPrivilegeScreen.Main),
            navigationPathAfterClosing(full, LSPrivilegeScreen.Advanced),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
                LSPrivilegeScreen.LoadConfig,
            ),
            navigationPathAfterClosing(
                full,
                LSPrivilegeScreen.UserProfileDetail("profile.conf"),
            ),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.Parameters,
            ),
            navigationPathAfterClosing(full, LSPrivilegeScreen.LoadConfig),
        )
        assertEquals(
            listOf(LSPrivilegeScreen.Main, LSPrivilegeScreen.Advanced),
            navigationPathAfterClosing(
                listOf(
                    LSPrivilegeScreen.Main,
                    LSPrivilegeScreen.Advanced,
                    LSPrivilegeScreen.About,
                ),
                LSPrivilegeScreen.About,
            ),
        )
    }

    @Test
    fun profileOverrideKeepsTheDetailPathWhenOpenedFromDetail() {
        val detailPath = listOf(
            LSPrivilegeScreen.Main,
            LSPrivilegeScreen.Advanced,
            LSPrivilegeScreen.Parameters,
            LSPrivilegeScreen.LoadConfig,
            LSPrivilegeScreen.UserProfileDetail("profile.conf"),
        )

        assertEquals(
            detailPath + LSPrivilegeScreen.ProfileOverride,
            navigationPathForProfileOverride(detailPath, fromDetail = true),
        )
        assertEquals(
            navigationPathFor(LSPrivilegeScreen.ProfileOverride),
            navigationPathForProfileOverride(navigationPathFor(LSPrivilegeScreen.Parameters), false),
        )
        assertEquals(
            navigationPathFor(LSPrivilegeScreen.ProfileOverride) + LSPrivilegeScreen.AdvancedOverride,
            navigationPathForAdvancedOverride(navigationPathFor(LSPrivilegeScreen.ProfileOverride)),
        )
    }

    @Test
    fun delayedEditSessionDoesNotPullTheUserBackFromAnotherScreen() {
        val origin = listOf(
            LSPrivilegeScreen.Main,
            LSPrivilegeScreen.Advanced,
            LSPrivilegeScreen.Parameters,
            LSPrivilegeScreen.LoadConfig,
            LSPrivilegeScreen.UserProfileDetail("profile.conf"),
        )
        val main = listOf(LSPrivilegeScreen.Main)
        val about = listOf(
            LSPrivilegeScreen.Main,
            LSPrivilegeScreen.Advanced,
            LSPrivilegeScreen.About,
        )

        assertEquals(
            main,
            navigationPathAfterEditSessionReady(main, origin, fromDetail = true),
        )
        assertEquals(
            about,
            navigationPathAfterEditSessionReady(about, origin, fromDetail = true),
        )
        assertEquals(
            origin + LSPrivilegeScreen.ProfileOverride,
            navigationPathAfterEditSessionReady(origin, origin, fromDetail = true),
        )
        assertEquals(
            navigationPathFor(LSPrivilegeScreen.ProfileOverride),
            navigationPathAfterEditSessionReady(
                navigationPathFor(LSPrivilegeScreen.Parameters),
                navigationPathFor(LSPrivilegeScreen.Parameters),
                fromDetail = false,
            ),
        )
    }

    @Test
    fun detailRenameAndRemovalKeepTheRestOfThePath() {
        val path = listOf(
            LSPrivilegeScreen.Main,
            LSPrivilegeScreen.Advanced,
            LSPrivilegeScreen.Parameters,
            LSPrivilegeScreen.LoadConfig,
            LSPrivilegeScreen.UserProfileDetail("old.conf"),
        )

        assertEquals(
            path.dropLast(1) + LSPrivilegeScreen.UserProfileDetail("new.conf"),
            navigationPathWithRenamedDetail(path, "old.conf", "new.conf"),
        )
        assertEquals(
            path.dropLast(1),
            navigationPathWithoutDetail(path, "old.conf"),
        )
        assertEquals(path, navigationPathWithoutDetail(path, "other.conf"))
    }

    @Test
    fun syncNavigationPathRetainsTheCommonPrefix() {
        val stack = mutableListOf<NavKey>(
            LSPrivilegeScreen.Main,
            LSPrivilegeScreen.Advanced,
            LSPrivilegeScreen.Parameters,
            LSPrivilegeScreen.LoadConfig,
        )

        syncNavigationPath(
            stack,
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.About,
            ),
        )
        assertEquals(
            listOf(
                LSPrivilegeScreen.Main,
                LSPrivilegeScreen.Advanced,
                LSPrivilegeScreen.About,
            ),
            stack.toList(),
        )

        syncNavigationPath(stack, listOf(LSPrivilegeScreen.Main))
        assertEquals(listOf(LSPrivilegeScreen.Main), stack.toList())
    }

    @Test
    fun navigationActionsSyncFromTheStateAfterTheDelegateRuns() {
        var state = LSPrivilegeUiState()
        val stack = mutableListOf<NavKey>(LSPrivilegeScreen.Main)
        val nextByMethod = mutableMapOf<String, List<LSPrivilegeScreen>>()
        val delegate = fakeActions { method, _ ->
            nextByMethod[method]?.let { state = state.copy(navigation = it) }
        }
        val actions = LSPrivilegeNavigationActions(delegate, stack) { state }

        val cases: List<Pair<String, (LSPrivilegeNavigationActions) -> Unit>> = listOf(
            "onOpenAdvanced" to { it.onOpenAdvanced() },
            "onOpenParameters" to { it.onOpenParameters() },
            "onOpenLoadConfig" to { it.onOpenLoadConfig() },
            "onOpenBuiltinProfiles" to { it.onOpenBuiltinProfiles() },
            "onOpenProfileOverrides" to { it.onOpenProfileOverrides() },
            "onOpenAdvancedOverrides" to { it.onOpenAdvancedOverrides() },
            "onShowAbout" to { it.onShowAbout() },
            "onCloseAdvancedOverrides" to { it.onCloseAdvancedOverrides() },
            "onCloseProfileOverrides" to { it.onCloseProfileOverrides() },
            "onCloseBuiltinProfiles" to { it.onCloseBuiltinProfiles() },
            "onCloseLoadConfig" to { it.onCloseLoadConfig() },
            "onCloseParameters" to { it.onCloseParameters() },
            "onCloseAdvanced" to { it.onCloseAdvanced() },
            "onCloseAbout" to { it.onCloseAbout() },
            "onCloseUserProfileDetail" to { it.onCloseUserProfileDetail() },
        )
        val expectedByMethod = mapOf(
            "onOpenAdvanced" to navigationPathFor(LSPrivilegeScreen.Advanced),
            "onOpenParameters" to navigationPathFor(LSPrivilegeScreen.Parameters),
            "onOpenLoadConfig" to navigationPathFor(LSPrivilegeScreen.LoadConfig),
            "onOpenBuiltinProfiles" to navigationPathFor(LSPrivilegeScreen.Builtin),
            "onOpenProfileOverrides" to navigationPathFor(LSPrivilegeScreen.ProfileOverride),
            "onOpenAdvancedOverrides" to navigationPathFor(LSPrivilegeScreen.AdvancedOverride),
            "onShowAbout" to navigationPathFor(LSPrivilegeScreen.About),
            "onCloseAdvancedOverrides" to navigationPathFor(LSPrivilegeScreen.ProfileOverride),
            "onCloseProfileOverrides" to navigationPathFor(LSPrivilegeScreen.Parameters),
            "onCloseBuiltinProfiles" to navigationPathFor(LSPrivilegeScreen.LoadConfig),
            "onCloseLoadConfig" to navigationPathFor(LSPrivilegeScreen.Parameters),
            "onCloseParameters" to navigationPathFor(LSPrivilegeScreen.Advanced),
            "onCloseAdvanced" to listOf(LSPrivilegeScreen.Main),
            "onCloseAbout" to navigationPathFor(LSPrivilegeScreen.Advanced),
            "onCloseUserProfileDetail" to navigationPathFor(LSPrivilegeScreen.LoadConfig),
        )
        nextByMethod.putAll(expectedByMethod)

        cases.forEach { (method, invoke) ->
            nextByMethod[method] = expectedByMethod.getValue(method)
            invoke(actions)
            assertEquals(method, expectedByMethod.getValue(method), stack.toList())
        }

        nextByMethod.clear()
        val before = stack.toList()
        actions.onOpenBuiltinProfiles()
        assertEquals(before, stack.toList())
    }

    @Test
    fun detailActionSyncsWithTheNameArgument() {
        var state = LSPrivilegeUiState()
        val stack = mutableListOf<NavKey>(LSPrivilegeScreen.Main)
        val delegate = fakeActions { method, args ->
            if (method == "onOpenUserProfileDetail") {
                val name = args?.firstOrNull() as String
                state = state.copy(
                    navigation = navigationPathFor(LSPrivilegeScreen.UserProfileDetail(name)),
                )
            }
        }
        val actions = LSPrivilegeNavigationActions(delegate, stack) { state }

        actions.onOpenUserProfileDetail("profile.conf")

        assertEquals(
            navigationPathFor(LSPrivilegeScreen.UserProfileDetail("profile.conf")),
            stack.toList(),
        )
    }

    private fun fakeActions(onCall: (String, Array<Any?>?) -> Unit): LSPrivilegeActions =
        Proxy.newProxyInstance(
            LSPrivilegeActions::class.java.classLoader,
            arrayOf(LSPrivilegeActions::class.java),
        ) { _, method, args ->
            onCall(method.name, args)
            null
        } as LSPrivilegeActions
}