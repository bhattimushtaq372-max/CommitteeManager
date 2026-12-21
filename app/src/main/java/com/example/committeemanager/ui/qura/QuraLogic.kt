package com.example.committeemanager.ui.qura

import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.data.model.CommitteeMember
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Shared Qura (lucky draw) rules, used by the Qura tab and the committee details screen. */
object QuraLogic {

    fun monthCount(committee: Committee): Int = committee.durationMonths.toIntOrNull()?.coerceIn(1, 60) ?: 12

    /** The first month whose payout has not been recorded yet. */
    fun currentMonthIndex(committee: Committee): Int {
        val months = monthCount(committee)
        return (0 until months).firstOrNull { it !in committee.paidOutMonths } ?: (months - 1)
    }

    /** Members who have not won any earlier draw. */
    /** Names that were in the bowl for [monthIndex]: everyone who had not won an earlier month. */
    fun candidatesForMonth(committee: Committee, monthIndex: Int): List<String> {
        val earlierWinners = committee.winnersByMonth.filterKeys { it != monthIndex }.values.toSet()
        return committee.members.filter { it.isActive && it.name !in earlierWinners }.map { it.name }
    }

    fun remainingCandidates(committee: Committee): List<CommitteeMember> {
        val drawnNames = committee.winnersByMonth.values.toSet()
        return committee.members.filter { it.isActive && it.name !in drawnNames }
    }

    sealed interface DrawResult {
        data class Drawn(val updated: Committee, val winnerName: String, val monthIndex: Int) : DrawResult
        data class AlreadyDrawn(val winnerName: String) : DrawResult
        data object NoCandidates : DrawResult
    }

    /** Picks a random winner for the current month, unless one was already drawn. */
    fun drawCurrentMonth(committee: Committee): DrawResult {
        val month = currentMonthIndex(committee)
        committee.winnersByMonth[month]?.let { return DrawResult.AlreadyDrawn(it) }
        val candidates = remainingCandidates(committee)
        if (candidates.isEmpty()) return DrawResult.NoCandidates
        val winner = candidates.random().name
        return DrawResult.Drawn(
            updated = committee.copy(winnersByMonth = committee.winnersByMonth + (month to winner)),
            winnerName = winner,
            monthIndex = month,
        )
    }

    /** Saves [winnerName] as the winner of the current month. */
    fun confirmWinner(committee: Committee, winnerName: String): Committee {
        val month = currentMonthIndex(committee)
        return committee.copy(winnersByMonth = committee.winnersByMonth + (month to winnerName))
    }

    fun monthlyAmount(committee: Committee): Long = committee.monthlyAmount.filter(Char::isDigit).toLongOrNull() ?: 0L

    /** What the winner receives each month: every member's instalment. */
    fun potAmount(committee: Committee): Long = monthlyAmount(committee) * activeMembers(committee).size

    fun activeMembers(committee: Committee) = committee.members.filter { it.isActive }

    /** Instalments recorded so far for the current month. */
    fun collectedAmount(committee: Committee): Long {
        val month = currentMonthIndex(committee)
        return monthlyAmount(committee) * activeMembers(committee).count { committee.paymentDates.containsKey(paymentKey(month, it.id)) }
    }

    fun formatRs(amount: Long): String = "Rs " + NumberFormat.getIntegerInstance(Locale.US).format(amount)

    /** Collection (due) date of a month: the start date moved forward by [monthIndex] months. */
    fun dueDate(committee: Committee, monthIndex: Int): Calendar {
        val calendar = Calendar.getInstance()
        runCatching {
            SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).apply { isLenient = false }.parse(committee.startDate)
        }.getOrNull()?.let { calendar.time = it }
        calendar.add(Calendar.MONTH, monthIndex)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar
    }

    fun format(calendar: Calendar, pattern: String): String =
        SimpleDateFormat(pattern, Locale.getDefault()).format(calendar.time)

    /** Whole days from today until the due date of the current month (negative when overdue). */
    fun daysUntilDue(committee: Committee): Int {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val due = dueDate(committee, currentMonthIndex(committee))
        return ((due.timeInMillis - today.timeInMillis) / 86_400_000L).toInt()
    }

    /** "AHT" style code: first letters of the name, padded from the rest of it. */
    fun nameCode(name: String): String {
        val letters = name.filter(Char::isLetter).uppercase()
        if (letters.isEmpty()) return "?"
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.size >= 3) return words.take(3).joinToString("") { it.take(1).uppercase() }
        return letters.take(3)
    }

    /** Payment keys look like "monthIndex:memberId". */
    fun paymentKey(monthIndex: Int, memberId: String) = "$monthIndex:$memberId"

    fun pendingMembers(committee: Committee): List<CommitteeMember> {
        val month = currentMonthIndex(committee)
        return activeMembers(committee).filterNot { committee.paymentDates.containsKey(paymentKey(month, it.id)) }
    }
}
