package com.example.committeemanager.data.model

data class HisaabItem(
    val memberName: String,
    val paymentDate: String,
    val amountText: String,
    val isOwed: Boolean = false
)
