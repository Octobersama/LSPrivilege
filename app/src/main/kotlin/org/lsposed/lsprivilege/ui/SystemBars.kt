package org.lsposed.lsprivilege.ui

import android.app.Activity
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Applies the window-level chrome for the active frontend without changing
 * decor-fits mode at runtime. API 30–34 keep the traditional inset window and
 * recolor the bars to the active surface; API 35+ is edge-to-edge by platform
 * policy and only needs the icon appearance flipped for the resolved theme.
 */
@Suppress("DEPRECATION") // Bar colors are still used on API 30–34.
@Composable
internal fun ApplyAppSystemBars(darkTheme: Boolean, backgroundColor: Color) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val activity = view.context.findActivity() as? ComponentActivity ?: return@SideEffect
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !darkTheme
        controller.isAppearanceLightNavigationBars = !darkTheme
        if (Build.VERSION.SDK_INT < 35) {
            val argb = backgroundColor.toArgb()
            window.statusBarColor = argb
            window.navigationBarColor = argb
            window.decorView.setBackgroundColor(argb)
        }
    }
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
