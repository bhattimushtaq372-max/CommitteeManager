package com.example.committeemanager.ui.language

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.committeemanager.R
import com.example.committeemanager.data.model.LanguageItem
import com.example.committeemanager.utils.LanguageManager

class LanguageViewModel : ViewModel() {

    private var allLanguages: List<LanguageItem> = emptyList()
    private var currentQuery: String = ""

    private val _languages = MutableLiveData<List<LanguageItem>>()
    val languages: LiveData<List<LanguageItem>> = _languages

    private val _selectedLanguage = MutableLiveData<LanguageItem>()
    val selectedLanguage: LiveData<LanguageItem> = _selectedLanguage

    fun initLanguages(context: Context) {
        if (allLanguages.isNotEmpty()) return

        val currentSavedLang = LanguageManager.getSavedLanguage(context)

        val list = listOf(
            LanguageItem(
                id = "english",
                title = "English",
                subtitle = "English",
                localeCode = "en",
                flagIconRes = R.drawable.ic_flag_uk,
            ),
            LanguageItem(
                id = "urdu",
                title = "Urdu",
                subtitle = "اردو زبان",
                localeCode = "ur",
                flagIconRes = R.drawable.ic_flag_pakistan,
            ),
            LanguageItem(
                id = "arabic",
                title = "Arabic",
                subtitle = "العربية",
                localeCode = "ar",
                flagIconRes = R.drawable.ic_flag_saudi,
            ),
            LanguageItem(
                id = "pashto",
                title = "Pashto",
                subtitle = "پښتو ژبه",
                localeCode = "ps",
                flagIconRes = R.drawable.ic_flag_afghanistan,
            ),
            LanguageItem(
                id = "sindhi",
                title = "Sindhi",
                subtitle = "سنڌي ٻولي",
                localeCode = "sd",
                flagIconRes = R.drawable.ic_flag_pakistan,
            ),
            LanguageItem(
                id = "punjabi",
                title = "Punjabi",
                subtitle = "پنجابی زبان",
                localeCode = "pa",
                flagIconRes = R.drawable.ic_flag_pakistan,
            ),
            LanguageItem(
                id = "hindi",
                title = "Hindi",
                subtitle = "हिंदी भाषा",
                localeCode = "hi",
                flagIconRes = R.drawable.ic_flag_india,
            ),
            LanguageItem(
                id = "turkish",
                title = "Turkish",
                subtitle = "Türkçe",
                localeCode = "tr",
                flagIconRes = R.drawable.ic_flag_turkey,
            ),
            LanguageItem(
                id = "persian",
                title = "Persian",
                subtitle = "فارسی",
                localeCode = "fa",
                flagIconRes = R.drawable.ic_flag_iran,
            ),
            LanguageItem(
                id = "bengali",
                title = "Bengali",
                subtitle = "বাংলা",
                localeCode = "bn",
                flagIconRes = R.drawable.ic_flag_bangladesh,
            ),
            LanguageItem(
                id = "french",
                title = "French",
                subtitle = "Français",
                localeCode = "fr",
                flagIconRes = R.drawable.ic_flag_france,
            ),
            LanguageItem(
                id = "spanish",
                title = "Spanish",
                subtitle = "Español",
                localeCode = "es",
                flagIconRes = R.drawable.ic_flag_spain,
            ),
        )

        val selectedCode = if (list.any { it.localeCode == currentSavedLang }) {
            currentSavedLang
        } else {
            LanguageManager.DEFAULT_LANGUAGE
        }

        allLanguages = list.map { item ->
            item.copy(isSelected = (item.localeCode == selectedCode))
        }

        _selectedLanguage.value = allLanguages.find { it.isSelected } ?: allLanguages.first()
        publishFilteredList()
    }

    fun selectLanguage(item: LanguageItem) {
        allLanguages = allLanguages.map {
            it.copy(isSelected = (it.id == item.id))
        }
        _selectedLanguage.value = allLanguages.find { it.id == item.id } ?: item
        publishFilteredList()
    }

    fun filterLanguages(query: String) {
        currentQuery = query.trim()
        publishFilteredList()
    }

    private fun publishFilteredList() {
        val filtered = if (currentQuery.isEmpty()) {
            allLanguages
        } else {
            allLanguages.filter {
                it.title.contains(currentQuery, ignoreCase = true) ||
                    it.subtitle.contains(currentQuery, ignoreCase = true) ||
                    it.localeCode.contains(currentQuery, ignoreCase = true)
            }
        }
        _languages.value = filtered
    }

    fun saveAndApplyLanguage(context: Context) {
        val selected = _selectedLanguage.value ?: return
        LanguageManager.saveLanguage(context, selected.localeCode)
    }
}
