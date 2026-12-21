package com.example.committeemanager.utils

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.util.TypedValue
import androidx.annotation.AttrRes
import androidx.annotation.StringRes
import androidx.annotation.StyleRes
import androidx.appcompat.app.AppCompatDelegate
import com.example.committeemanager.R
import java.lang.ref.WeakReference

/** Light / dark theme and the colour theme chosen in Settings. Light and Royal Navy & Gold (the original blue) are the defaults. */
object ThemeManager {
    private const val PREF_NAME = "app_prefs"
    private const val KEY_DARK = "dark_theme"
    private const val KEY_COLOR = "color_theme"

    /** The colour themes offered in Settings, in the order they are shown. */
    enum class ColorTheme(val id: String, @StyleRes val overlay: Int, @StringRes val label: Int) {
        NAVY_GOLD("blue", R.style.ThemeOverlay_CommitteeManager_Blue, R.string.theme_navy_gold),
        PURPLE_ROSE("purple", R.style.ThemeOverlay_CommitteeManager_Purple, R.string.theme_purple_rose),
        EMERALD("emerald", R.style.ThemeOverlay_CommitteeManager_Emerald, R.string.theme_emerald),
        ROYAL_SILVER("royal", R.style.ThemeOverlay_CommitteeManager_Royal, R.string.theme_royal_silver),
        SUNSET_RED("red", R.style.ThemeOverlay_CommitteeManager_Red, R.string.theme_sunset_red),
        CREAM_CHAMPAGNE("cream", R.style.ThemeOverlay_CommitteeManager_Cream, R.string.theme_cream_champagne),
    }

    private val openActivities = mutableListOf<WeakReference<Activity>>()

    /** Call once from Application.onCreate: applies the saved choices to every screen the app opens. */
    fun init(app: Application) {
        applyNightMode(isDarkSaved(app))
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            // Runs inside super.onCreate(), before the screen inflates its views.
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                activity.theme.applyStyle(savedColor(activity).overlay, true)
                openActivities.add(WeakReference(activity))
            }
            override fun onActivityDestroyed(activity: Activity) {
                openActivities.removeAll { it.get() == null || it.get() === activity }
            }
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        })
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isDarkSaved(context: Context): Boolean = prefs(context).getBoolean(KEY_DARK, false)

    /** Saves the choice and switches every open screen to it. */
    fun setDark(context: Context, dark: Boolean) {
        prefs(context).edit().putBoolean(KEY_DARK, dark).apply()
        applyNightMode(dark)
    }

    fun savedColor(context: Context): ColorTheme {
        val id = prefs(context).getString(KEY_COLOR, null)
        return ColorTheme.entries.firstOrNull { it.id == id } ?: ColorTheme.NAVY_GOLD
    }

    /** Saves the colour theme and redraws every open screen in it. */
    fun setColor(context: Context, theme: ColorTheme) {
        if (savedColor(context) == theme) return
        prefs(context).edit().putString(KEY_COLOR, theme.id).apply()
        openActivities.mapNotNull { it.get() }.filterNot { it.isFinishing }.forEach { it.recreate() }
    }

    private fun applyNightMode(dark: Boolean) {
        val mode = if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        if (AppCompatDelegate.getDefaultNightMode() != mode) AppCompatDelegate.setDefaultNightMode(mode)
    }
}

/** True when this screen is showing the dark theme. */
val Context.isDarkTheme: Boolean
    get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

/** True when the colour theme's headers are light (Cream), so text and system-bar icons on them must be dark. */
val Context.isLightBrand: Boolean
    get() = androidx.core.graphics.ColorUtils.calculateLuminance(themeColor(R.attr.brand900)) > 0.5

/** A colour of the current colour theme, e.g. themeColor(R.attr.brand900). */
fun Context.themeColor(@AttrRes attr: Int): Int {
    val value = TypedValue()
    theme.resolveAttribute(attr, value, true)
    return if (value.resourceId != 0) getColor(value.resourceId) else value.data
}

/**
 * This context forced to the light theme, in the user's colour theme. Use it to draw things that leave
 * the app (shared pictures, PDFs, videos), so they look the same in light and dark mode.
 */
fun Context.lightThemed(): Context {
    val config = Configuration(resources.configuration)
    config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
    return androidx.appcompat.view.ContextThemeWrapper(createConfigurationContext(config), R.style.Theme_CommitteeManager).also {
        it.theme.applyStyle(ThemeManager.savedColor(this).overlay, true)
    }
}
