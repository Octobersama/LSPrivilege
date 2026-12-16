package org.lsposed.lsprivilege.data

import android.app.Application
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.lsposed.lsprivilege.domain.model.AppearanceSettings
import org.lsposed.lsprivilege.domain.model.ThemeMode
import org.lsposed.lsprivilege.domain.model.UiStyle

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppearanceSettingsTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val preferences = context.getSharedPreferences(
        "appearance_settings_test",
        Context.MODE_PRIVATE,
    )
    private val store = AppearanceSettingsStore(preferences)

    @Test
    fun defaultsUseMaterialSystemThemeAndDynamicColor() {
        assertEquals(
            AppearanceSettings(
                uiStyle = UiStyle.MATERIAL_EXPRESSIVE,
                themeMode = ThemeMode.SYSTEM,
                dynamicColorEnabled = true,
            ),
            store.load(),
        )
    }

    @Test
    fun persistedChoicesSurviveANewStoreInstance() {
        store.setUiStyle(UiStyle.MATERIAL_EXPRESSIVE)
        store.setThemeMode(ThemeMode.DARK)
        store.setDynamicColorEnabled(false)

        val reloaded = AppearanceSettingsStore(
            context.getSharedPreferences("appearance_settings_test", Context.MODE_PRIVATE),
        ).load()

        assertEquals(UiStyle.MATERIAL_EXPRESSIVE, reloaded.uiStyle)
        assertEquals(ThemeMode.DARK, reloaded.themeMode)
        assertFalse(reloaded.dynamicColorEnabled)
    }

    @Test
    fun unknownPersistedValuesFallBackToDefaults() {
        preferences.edit()
            .putString(AppearanceSettingsStore.KeyUiStyle, "unknown")
            .putString(AppearanceSettingsStore.KeyThemeMode, "unknown")
            .commit()

        val loaded = store.load()

        assertEquals(UiStyle.MATERIAL_EXPRESSIVE, loaded.uiStyle)
        assertEquals(ThemeMode.SYSTEM, loaded.themeMode)
    }

    @Test
    fun themeModeResolvesDarkAgainstSystemSetting() {
        assertFalse(ThemeMode.LIGHT.isDark(systemInDarkTheme = true))
        assertEquals(true, ThemeMode.DARK.isDark(systemInDarkTheme = false))
        assertEquals(true, ThemeMode.SYSTEM.isDark(systemInDarkTheme = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemInDarkTheme = false))
    }
}
