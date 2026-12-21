package com.example.committeemanager.ui.premium

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

enum class PlanType {
    MONTHLY, YEARLY
}

class PremiumViewModel : ViewModel() {

    private val _selectedPlan = MutableLiveData<PlanType>(PlanType.YEARLY)
    val selectedPlan: LiveData<PlanType> = _selectedPlan

    fun selectPlan(plan: PlanType) {
        _selectedPlan.value = plan
    }
}