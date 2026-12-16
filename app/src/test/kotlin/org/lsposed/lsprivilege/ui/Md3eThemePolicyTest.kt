package org.lsposed.lsprivilege.ui

import android.app.Application
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class Md3eThemePolicyTest {
    private val context: Application = RuntimeEnvironment.getApplication()

    @Test
    @Config(sdk = [30])
    fun api30UsesCompiledFallbackEvenWhenDynamicColorIsEnabled() {
        val light = resolveMd3eColorScheme(
            context = context,
            darkTheme = false,
            dynamicColorEnabled = true,
        )
        val dark = resolveMd3eColorScheme(
            context = context,
            darkTheme = true,
            dynamicColorEnabled = true,
        )

        assertEquals(Color(0xFF4B5C92), light.primary)
        assertEquals(Color(0xFFFAF8FF), light.surface)
        assertEquals(Color(0xFFB4C5FF), dark.primary)
        assertEquals(Color(0xFF121318), dark.surface)
    }

    @Test
    fun disabledDynamicColorUsesCompiledSchemeOnNewerApi() {
        val light = resolveMd3eColorScheme(
            context = context,
            darkTheme = false,
            dynamicColorEnabled = false,
        )
        val dark = resolveMd3eColorScheme(
            context = context,
            darkTheme = true,
            dynamicColorEnabled = false,
        )

        assertEquals(Color(0xFF4B5C92), light.primary)
        assertEquals(Color(0xFF121318), dark.surface)
    }

    @Test
    fun enabledDynamicColorUsesWallpaperSchemeOnApi31Plus() {
        val light = resolveMd3eColorScheme(
            context = context,
            darkTheme = false,
            dynamicColorEnabled = true,
        )
        val dark = resolveMd3eColorScheme(
            context = context,
            darkTheme = true,
            dynamicColorEnabled = true,
        )

        assertEquals(dynamicLightColorScheme(context).primary, light.primary)
        assertEquals(dynamicDarkColorScheme(context).primary, dark.primary)
    }
}
