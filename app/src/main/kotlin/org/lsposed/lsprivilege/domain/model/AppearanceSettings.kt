package org.lsposed.lsprivilege.domain.model

/** Frontend design system; Material is the default while persisted Miuix choices remain honored. */
enum class UiStyle(val preferenceValue: String) {
    MIUIX("miuix"),
    MATERIAL_EXPRESSIVE("material_expressive");

    companion object {
        fun fromPreference(value: String?): UiStyle =
            entries.firstOrNull { it.preferenceValue == value } ?: MATERIAL_EXPRESSIVE
    }
}

/** Light/dark selection shared by both frontends. */
enum class ThemeMode(val preferenceValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    fun isDark(systemInDarkTheme: Boolean): Boolean = when (this) {
        SYSTEM -> systemInDarkTheme
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromPreference(value: String?): ThemeMode =
            entries.firstOrNull { it.preferenceValue == value } ?: SYSTEM
    }
}

data class AppearanceSettings(
    val uiStyle: UiStyle = UiStyle.MATERIAL_EXPRESSIVE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
)
