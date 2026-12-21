package com.example.committeemanager.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

data class OnboardingPage(
    @param:StringRes val titleRes: Int,
    @param:StringRes val highlightedWordRes: Int? = null,
    @param:StringRes val subtitleRes: Int,
    @param:DrawableRes val graphicRes: Int,
    @param:StringRes val buttonTextRes: Int,
)
