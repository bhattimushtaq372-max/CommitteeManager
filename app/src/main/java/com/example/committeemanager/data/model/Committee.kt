package com.example.committeemanager.data.model

data class Committee(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val monthlyAmount: String,
    val nextPayment: String = "Next: 5 Jan",
    val progressPercent: Int = 0,
    val progressColorType: ProgressColorType = ProgressColorType.YELLOW,
    val iconType: IconType = IconType.FAMILY,
    val status: String = "Active",
    val durationMonths: String = "12",
    val startDate: String = "5 Jan 2027",
    val endOfMonth: String = "5th of each month",
    val type: String = "Family Welfare",
    val members: List<CommitteeMember> = emptyList(),
    val paymentDates: Map<String, Long> = emptyMap(),
    val winnersByMonth: Map<Int, String> = emptyMap(),
    val paidOutMonths: Set<Int> = emptySet(),
    /** When each month's payout was recorded (month index → time in ms). */
    val payoutDates: Map<Int, Long> = emptyMap(),
)

enum class IconType {
    FAMILY,
    OFFICE,
    MASJID
}

enum class ProgressColorType {
    YELLOW,
    BLUE,
    NAVY
}
