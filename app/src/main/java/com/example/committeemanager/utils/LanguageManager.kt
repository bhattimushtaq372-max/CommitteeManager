package com.example.committeemanager.utils

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LanguageManager {

    private const val PREF_NAME = "app_language_prefs"
    private const val KEY_SELECTED_LANGUAGE = "selected_language_code"
    private const val KEY_HAS_SELECTED_LANGUAGE = "has_selected_language"
    const val DEFAULT_LANGUAGE = "en"

    private val RTL_LANGUAGES = setOf("ur", "ar", "ps", "sd", "fa", "pa")

    fun saveLanguage(context: Context, languageCode: String) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SELECTED_LANGUAGE, languageCode)
            .putBoolean(KEY_HAS_SELECTED_LANGUAGE, true)
            .apply()

        applyLanguage(languageCode)
    }

    fun hasSelectedLanguage(context: Context): Boolean {
        val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HAS_SELECTED_LANGUAGE, false)
    }

    fun getSavedLanguage(context: Context): String {
        val prefs: SharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_SELECTED_LANGUAGE, null)
        if (!saved.isNullOrBlank()) {
            return saved
        }
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            return appLocales[0]?.language ?: DEFAULT_LANGUAGE
        }
        return DEFAULT_LANGUAGE
    }

    fun applyLanguage(languageCode: String) {
        val currentTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (currentTags == languageCode) return
        val appLocales = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(appLocales)
    }

    fun applySavedLanguage(context: Context) {
        if (!hasSelectedLanguage(context)) return
        val savedLang = getSavedLanguage(context)
        applyLanguage(savedLang)
    }

    fun getLocalizedContext(context: Context, languageCode: String): Context {
        val locale = Locale.forLanguageTag(languageCode)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    fun isRtlLanguage(languageCode: String): Boolean {
        return languageCode in RTL_LANGUAGES
    }
}
