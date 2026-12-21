package com.example.committeemanager.data.model

data class ScheduleItem(
    val monthNumber: Int,
    val monthName: String,
    val winnerName: String? = null,
    val statusType: ScheduleStatusType
)

enum class ScheduleStatusType {
    COMPLETED,
    CURRENT,
    UPCOMING
}
