package app.cashbook.domain

import app.cashbook.data.Entry
import app.cashbook.data.EntryType
import org.junit.Assert.assertEquals
import org.junit.Test

class SummaryTest {
    private fun entry(type: EntryType, amount: Long, category: String) =
        Entry(type = type, amountMinor = amount, category = category, note = "", timestamp = 0)

    @Test
    fun `totals cash in, spending and net`() {
        val summary = summarize(
            listOf(
                entry(EntryType.CASH_IN, 500_00, "ATM withdrawal"),
                entry(EntryType.EXPENSE, 120_00, "Food"),
                entry(EntryType.EXPENSE, 30_00, "Transport"),
            )
        )
        assertEquals(500_00L, summary.cashInMinor)
        assertEquals(150_00L, summary.spentMinor)
        assertEquals(350_00L, summary.netMinor)
    }

    @Test
    fun `groups expenses by category largest first and ignores cash in`() {
        val summary = summarize(
            listOf(
                entry(EntryType.EXPENSE, 50_00, "Transport"),
                entry(EntryType.EXPENSE, 100_00, "Food"),
                entry(EntryType.EXPENSE, 20_00, "Food"),
                entry(EntryType.CASH_IN, 999_00, "Salary"),
            )
        )
        assertEquals(
            listOf(CategoryTotal("Food", 120_00), CategoryTotal("Transport", 50_00)),
            summary.spendingByCategory,
        )
    }

    @Test
    fun `empty list gives zeros`() {
        val summary = summarize(emptyList())
        assertEquals(0L, summary.netMinor)
        assertEquals(emptyList<CategoryTotal>(), summary.spendingByCategory)
    }
}
