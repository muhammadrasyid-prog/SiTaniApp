package com.example.sitani.ui.layout

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun AdaptiveStatusBarEffect(isDarkHeader: Boolean) {
    val view = LocalView.current
    val isDarkTheme = isSystemInDarkTheme()
    val useLightStatusBars = if (isDarkHeader) false else !isDarkTheme

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useLightStatusBars
            controller.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }
}
