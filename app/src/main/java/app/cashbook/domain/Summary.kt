package app.cashbook.domain

import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Total spent on one day, for the daily spending chart. */
data class DaySpend(val date: LocalDate, val spentMinor: Long)

data class PeriodStats(
    val cashInMinor: Long,
    val spentMinor: Long,
    /** One bar per day of the period, cash in excluded. */
    val dailySpending: List<DaySpend>,
    /** Spent ÷ days elapsed so far in the period. */
    val averagePerDayMinor: Long,
    /** Same for the period before, for comparison. */
    val previousAveragePerDayMinor: Long,
) {
    val netMinor: Long get() = cashInMinor - spentMinor
}

/**
 * Totals, daily spending and daily averages for [period].
 * [entries] must already be limited to [period], [previousEntries] to the period before it.
 */
fun periodStats(
    period: Period,
    entries: List<Entry>,
    previousEntries: List<Entry>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): PeriodStats {
    val expenses = entries.filter { it.type == EntryType.EXPENSE }
    val spentByDay = expenses.groupBy { it.localDate(zone) }.mapValues { (_, items) -> items.sumOf { it.amountMinor } }
    val spent = expenses.sumOf { it.amountMinor }
    val previousSpent = previousEntries.filter { it.type == EntryType.EXPENSE }.sumOf { it.amountMinor }

    return PeriodStats(
        cashInMinor = entries.filter { it.type == EntryType.CASH_IN }.sumOf { it.amountMinor },
        spentMinor = spent,
        dailySpending = period.days.map { DaySpend(it, spentByDay[it] ?: 0L) },
        averagePerDayMinor = averagePerDay(spent, period.elapsedDays(today)),
        previousAveragePerDayMinor = averagePerDay(previousSpent, period.previous().elapsedDays(today)),
    )
}

/** Rounded to the nearest minor unit; zero when no days have passed. */
private fun averagePerDay(totalMinor: Long, days: Int): Long =
    if (days <= 0) 0L else (totalMinor + days / 2) / days

fun Entry.localDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
