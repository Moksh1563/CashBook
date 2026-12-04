package app.cashbook.domain

import app.cashbook.data.Entry
import app.cashbook.data.EntryType

data class CategoryTotal(val category: String, val amountMinor: Long)

data class PeriodSummary(
    val cashInMinor: Long,
    val spentMinor: Long,
    /** Expense totals per category, largest first. */
    val spendingByCategory: List<CategoryTotal>,
) {
    val netMinor: Long get() = cashInMinor - spentMinor
}

fun summarize(entries: List<Entry>): PeriodSummary {
    val (expenses, cashIn) = entries.partition { it.type == EntryType.EXPENSE }
    val byCategory = expenses
        .groupBy { it.category }
        .map { (category, items) -> CategoryTotal(category, items.sumOf { it.amountMinor }) }
        .sortedByDescending { it.amountMinor }
    return PeriodSummary(
        cashInMinor = cashIn.sumOf { it.amountMinor },
        spentMinor = expenses.sumOf { it.amountMinor },
        spendingByCategory = byCategory,
    )
}
