package com.example.committeemanager.data.model

import androidx.annotation.DrawableRes

data class LanguageItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val localeCode: String,
    @param:DrawableRes val flagIconRes: Int,
    val isSelected: Boolean = false,
)
