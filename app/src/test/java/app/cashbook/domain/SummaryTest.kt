package app.cashbook.domain

import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class SummaryTest {
    private val zone = ZoneOffset.UTC
    private val week = Period.containing(PeriodType.WEEK, LocalDate.of(2026, 12, 3)) // Mon 30 Nov – Sun 6 Dec

    private fun entry(type: EntryType, amount: Long, date: LocalDate) = Entry(
        type = type,
        amountMinor = amount,
        category = "Other",
        note = "",
        timestamp = date.atTime(12, 0).toInstant(zone).toEpochMilli(),
    )

    @Test
    fun `totals cash in, spending and net`() {
        val stats = periodStats(
            period = week,
            entries = listOf(
                entry(EntryType.CASH_IN, 500_00, LocalDate.of(2026, 12, 1)),
                entry(EntryType.EXPENSE, 120_00, LocalDate.of(2026, 12, 1)),
                entry(EntryType.EXPENSE, 30_00, LocalDate.of(2026, 12, 2)),
            ),
            previousEntries = emptyList(),
            today = LocalDate.of(2026, 12, 10),
            zone = zone,
        )
        assertEquals(500_00L, stats.cashInMinor)
        assertEquals(150_00L, stats.spentMinor)
        assertEquals(350_00L, stats.netMinor)
    }

    @Test
    fun `daily spending has one bar per day and ignores cash in`() {
        val stats = periodStats(
            period = week,
            entries = listOf(
                entry(EntryType.EXPENSE, 100_00, LocalDate.of(2026, 11, 30)),
                entry(EntryType.EXPENSE, 20_00, LocalDate.of(2026, 11, 30)),
                entry(EntryType.CASH_IN, 999_00, LocalDate.of(2026, 12, 2)),
                entry(EntryType.EXPENSE, 50_00, LocalDate.of(2026, 12, 6)),
            ),
            previousEntries = emptyList(),
            today = LocalDate.of(2026, 12, 10),
            zone = zone,
        )
        assertEquals(7, stats.dailySpending.size)
        assertEquals(DaySpend(LocalDate.of(2026, 11, 30), 120_00), stats.dailySpending.first())
        assertEquals(0L, stats.dailySpending[2].spentMinor)
        assertEquals(DaySpend(LocalDate.of(2026, 12, 6), 50_00), stats.dailySpending.last())
    }

    @Test
    fun `average uses days elapsed so far and compares with full previous period`() {
        val stats = periodStats(
            period = week,
            entries = listOf(entry(EntryType.EXPENSE, 300_00, LocalDate.of(2026, 11, 30))),
            previousEntries = listOf(entry(EntryType.EXPENSE, 700_00, LocalDate.of(2026, 11, 25))),
            today = LocalDate.of(2026, 12, 2), // Wednesday: 3 days elapsed
            zone = zone,
        )
        assertEquals(100_00L, stats.averagePerDayMinor)
        assertEquals(100_00L, stats.previousAveragePerDayMinor)
    }

    @Test
    fun `average rounds to nearest minor unit and is zero for a future period`() {
        val rounded = periodStats(
            period = week,
            entries = listOf(entry(EntryType.EXPENSE, 10_00, LocalDate.of(2026, 11, 30))),
            previousEntries = emptyList(),
            today = LocalDate.of(2026, 12, 20),
            zone = zone,
        )
        assertEquals(1_43L, rounded.averagePerDayMinor) // 1000 / 7 = 142.86

        val future = periodStats(week, emptyList(), emptyList(), today = LocalDate.of(2026, 11, 1), zone = zone)
        assertEquals(0L, future.averagePerDayMinor)
    }
}
