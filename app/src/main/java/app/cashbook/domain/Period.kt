package app.cashbook.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class PeriodType { DAY, WEEK, MONTH }

/** A calendar day, Monday-to-Sunday week, or month, starting at [start]. */
data class Period(val type: PeriodType, val start: LocalDate) {

    val endExclusive: LocalDate
        get() = shift(start, 1)

    val days: List<LocalDate>
        get() = (0 until ChronoUnit.DAYS.between(start, endExclusive)).map { start.plusDays(it) }

    fun previous() = Period(type, shift(start, -1))

    fun next() = Period(type, shift(start, 1))

    operator fun contains(date: LocalDate) = !date.isBefore(start) && date.isBefore(endExclusive)

    /** Days of this period up to and including [today]: all of a past period, none of a future one. */
    fun elapsedDays(today: LocalDate): Int = when {
        today.isBefore(start) -> 0
        !today.isBefore(endExclusive) -> days.size
        else -> ChronoUnit.DAYS.between(start, today).toInt() + 1
    }

    private fun shift(date: LocalDate, amount: Long): LocalDate = when (type) {
        PeriodType.DAY -> date.plusDays(amount)
        PeriodType.WEEK -> date.plusWeeks(amount)
        PeriodType.MONTH -> date.plusMonths(amount)
    }

    companion object {
        fun containing(type: PeriodType, date: LocalDate) = Period(
            type,
            when (type) {
                PeriodType.DAY -> date
                PeriodType.WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                PeriodType.MONTH -> date.withDayOfMonth(1)
            },
        )
    }
}
