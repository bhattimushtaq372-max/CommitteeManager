package com.example.committeemanager.utils

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding

/** Makes this (empty) view exactly as tall as the status bar, so content below it clears the bar. */
fun View.matchStatusBarHeight() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
        view.updateLayoutParams { height = top }
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

/** Adds the navigation bar / keyboard height to this view's bottom padding. */
fun View.padForNavigationBar() {
    val initialBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime())
        view.updatePadding(bottom = initialBottom + bars.bottom)
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

/**
 * Draws the activity behind the status and navigation bars, with icon colours to match the screen.
 * [darkStatusIcons] / [darkNavIcons] describe the light theme; in the dark theme light screens turn dark,
 * so the icons are always light there.
 */
fun android.app.Activity.enableEdgeToEdge(darkStatusIcons: Boolean, darkNavIcons: Boolean = true) {
    val dark = isDarkTheme
    androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
    }
    window.statusBarColor = android.graphics.Color.TRANSPARENT
    window.navigationBarColor = android.graphics.Color.TRANSPARENT
    androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
        // Light screens: dark icons unless in dark mode. Header/brand screens: dark icons only on a light (Cream) theme.
        isAppearanceLightStatusBars = if (darkStatusIcons) !dark else isLightBrand
        isAppearanceLightNavigationBars = if (darkNavIcons) !dark else isLightBrand
    }
}
