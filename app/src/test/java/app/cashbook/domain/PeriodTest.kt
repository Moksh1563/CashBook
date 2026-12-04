package app.cashbook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodTest {
    private val thursday = LocalDate.of(2026, 12, 3)

    @Test
    fun `week starts on monday and has seven days`() {
        val week = Period.containing(PeriodType.WEEK, thursday)
        assertEquals(LocalDate.of(2026, 11, 30), week.start)
        assertEquals(LocalDate.of(2026, 12, 7), week.endExclusive)
        assertEquals(7, week.days.size)
    }

    @Test
    fun `month starts on the first and covers all its days`() {
        val month = Period.containing(PeriodType.MONTH, thursday)
        assertEquals(LocalDate.of(2026, 12, 1), month.start)
        assertEquals(31, month.days.size)
    }

    @Test
    fun `day period is just that day`() {
        val day = Period.containing(PeriodType.DAY, thursday)
        assertEquals(listOf(thursday), day.days)
    }

    @Test
    fun `previous and next move by one period`() {
        val month = Period.containing(PeriodType.MONTH, thursday)
        assertEquals(LocalDate.of(2026, 11, 1), month.previous().start)
        assertEquals(LocalDate.of(2027, 1, 1), month.next().start)
        assertEquals(30, month.previous().days.size)
    }

    @Test
    fun `contains checks the date range`() {
        val week = Period.containing(PeriodType.WEEK, thursday)
        assertTrue(LocalDate.of(2026, 12, 6) in week)
        assertFalse(LocalDate.of(2026, 12, 7) in week)
    }

    @Test
    fun `elapsed days stop at today for the current period`() {
        val month = Period.containing(PeriodType.MONTH, thursday)
        assertEquals(3, month.elapsedDays(today = thursday))
        assertEquals(31, month.elapsedDays(today = LocalDate.of(2027, 2, 1)))
        assertEquals(0, month.elapsedDays(today = LocalDate.of(2026, 11, 15)))
    }
}
