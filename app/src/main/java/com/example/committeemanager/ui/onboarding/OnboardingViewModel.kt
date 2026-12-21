package com.example.committeemanager.ui.onboarding

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.committeemanager.R
import com.example.committeemanager.data.model.OnboardingPage

class OnboardingViewModel : ViewModel() {

    private val _pages = MutableLiveData<List<OnboardingPage>>()
    val pages: LiveData<List<OnboardingPage>> = _pages

    private val _currentPageIndex = MutableLiveData(0)
    val currentPageIndex: LiveData<Int> = _currentPageIndex

    init {
        _pages.value = listOf(
            OnboardingPage(
                titleRes = R.string.onboarding_title_1,
                subtitleRes = R.string.onboarding_desc_1,
                graphicRes = R.drawable.onboarding1_img,
                buttonTextRes = R.string.btn_next,
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_title_3,
                subtitleRes = R.string.onboarding_desc_3,
                graphicRes = R.drawable.onboarding2_img,
                buttonTextRes = R.string.btn_next,
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_title_2,
                highlightedWordRes = R.string.onboarding_highlight_2,
                subtitleRes = R.string.onboarding_desc_2,
                graphicRes = R.drawable.onboarding3_img,
                buttonTextRes = R.string.btn_get_started,
            ),
        )
    }

    fun onPageChanged(index: Int) {
        _currentPageIndex.value = index
    }
}
