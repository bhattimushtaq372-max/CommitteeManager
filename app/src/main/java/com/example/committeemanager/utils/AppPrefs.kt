package com.example.committeemanager.utils

import android.content.Context

/** Small app-wide flags. */
object AppPrefs {
    private const val PREF_NAME = "app_prefs"
    private const val KEY_INTRO_DONE = "intro_done"

    /** True once the first-time flow (language → onboarding → premium) has reached Home. */
    fun isIntroDone(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getBoolean(KEY_INTRO_DONE, false)

    fun setIntroDone(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putBoolean(KEY_INTRO_DONE, true).apply()
    }
}
