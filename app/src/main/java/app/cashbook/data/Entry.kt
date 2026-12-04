package app.cashbook.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EntryType { EXPENSE, CASH_IN }

/** One cash movement. [amountMinor] is in the currency's smallest unit (paise, cents). */
@Entity(tableName = "entries", indices = [Index("timestamp")])
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: EntryType,
    val amountMinor: Long,
    val category: String,
    val note: String,
    val timestamp: Long,
)

object Categories {
    val expense = listOf(
        "Food", "Groceries", "Transport", "Shopping", "Bills",
        "Health", "Entertainment", "Education", "Other",
    )
    val cashIn = listOf("ATM withdrawal", "Salary", "Gift", "Refund", "Other")

    fun forType(type: EntryType) = if (type == EntryType.EXPENSE) expense else cashIn
}
