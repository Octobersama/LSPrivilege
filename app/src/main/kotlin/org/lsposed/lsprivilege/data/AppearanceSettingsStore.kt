package org.lsposed.lsprivilege.data

import android.content.SharedPreferences
import androidx.core.content.edit
import org.lsposed.lsprivilege.domain.model.AppearanceSettings
import org.lsposed.lsprivilege.domain.model.ThemeMode
import org.lsposed.lsprivilege.domain.model.UiStyle

/** Single authority for persisted frontend appearance preferences. */
internal class AppearanceSettingsStore(private val preferences: SharedPreferences) {
    fun load(): AppearanceSettings = AppearanceSettings(
        uiStyle = UiStyle.fromPreference(preferences.getString(KeyUiStyle, null)),
        themeMode = ThemeMode.fromPreference(preferences.getString(KeyThemeMode, null)),
        dynamicColorEnabled = preferences.getBoolean(KeyDynamicColor, true),
    )

    fun setUiStyle(style: UiStyle) {
        preferences.edit { putString(KeyUiStyle, style.preferenceValue) }
    }

    fun setThemeMode(mode: ThemeMode) {
        preferences.edit { putString(KeyThemeMode, mode.preferenceValue) }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        preferences.edit { putBoolean(KeyDynamicColor, enabled) }
    }

    internal companion object {
        const val KeyUiStyle = "ui_style"
        const val KeyThemeMode = "theme_mode"
        const val KeyDynamicColor = "dynamic_color_enabled"
    }
}
