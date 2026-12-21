package com.example.committeemanager.ui.reports

import com.example.committeemanager.data.model.Committee
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** One bar of the monthly collection chart. */
data class MonthBar(val label: String, val paid: Long, val total: Long)

data class CommitteeReport(
    val bars: List<MonthBar>,
    val yearLabel: String,
    val currentMonthLabel: String,
    val currentPaid: Long,
    val currentPending: Long,
) {
    val currentPercent: Int
        get() = if (currentPaid + currentPending == 0L) 0
        else ((currentPaid * 100) / (currentPaid + currentPending)).toInt()
}

/** Turns a committee's payment records into chart-ready monthly totals. */
object ReportCalculator {

    private const val MAX_BARS = 12

    fun build(committee: Committee, locale: Locale = Locale.getDefault()): CommitteeReport {
        val amount = committee.monthlyAmount.filter(Char::isDigit).toLongOrNull() ?: 0L
        val months = (committee.durationMonths.toIntOrNull() ?: 12).coerceIn(1, 60)
        val memberCount = committee.members.size
        val start = parseStartDate(committee.startDate)

        // The "current" month is the first one whose payout has not happened yet.
        val activeMonth = (0 until months).firstOrNull { it !in committee.paidOutMonths } ?: (months - 1)

        // Show at most 12 bars, keeping the active month in view.
        val firstShown = (activeMonth - MAX_BARS / 2).coerceIn(0, (months - MAX_BARS).coerceAtLeast(0))
        val lastShown = minOf(months, firstShown + MAX_BARS)

        val labelFormat = SimpleDateFormat("MMM", locale)
        val bars = (firstShown until lastShown).map { month ->
            val paidCount = committee.paymentDates.keys.count { it.startsWith("$month:") }
            MonthBar(
                label = labelFormat.format(monthDate(start, month).time),
                paid = paidCount * amount,
                total = memberCount * amount,
            )
        }

        val activePaid = committee.paymentDates.keys.count { it.startsWith("$activeMonth:") } * amount
        val activeTotal = memberCount * amount
        return CommitteeReport(
            bars = bars,
            yearLabel = monthDate(start, firstShown).get(Calendar.YEAR).toString(),
            currentMonthLabel = labelFormat.format(monthDate(start, activeMonth).time),
            currentPaid = activePaid,
            currentPending = (activeTotal - activePaid).coerceAtLeast(0),
        )
    }

    private fun parseStartDate(text: String): Calendar = Calendar.getInstance().apply {
        val parsed = runCatching { SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).parse(text) }.getOrNull()
        if (parsed != null) time = parsed
        set(Calendar.DAY_OF_MONTH, 1)
    }

    private fun monthDate(start: Calendar, offset: Int): Calendar =
        (start.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
}
