package org.lsposed.lsprivilege.domain.model

/** Frontend design system; Miuix remains the default for existing installs. */
enum class UiStyle(val preferenceValue: String) {
    MIUIX("miuix"),
    MATERIAL_EXPRESSIVE("material_expressive");

    companion object {
        fun fromPreference(value: String?): UiStyle =
            entries.firstOrNull { it.preferenceValue == value } ?: MIUIX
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
    val uiStyle: UiStyle = UiStyle.MIUIX,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
)
