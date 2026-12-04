package app.cashbook.domain

import app.cashbook.data.EntryType
import java.math.BigDecimal

/** What a spoken phrase like "500 rupees expense for lunch" turns into. */
data class ParsedEntry(
    val type: EntryType,
    val amountMinor: Long,
    val category: String,
    val note: String,
)

/**
 * Turns a free-form English phrase (from speech recognition or Bixby) into an entry.
 * Rule-based on purpose: predictable, offline, and easy to extend with new keywords.
 */
object VoicePhraseParser {

    private const val SCALE = 2

    /** ₹1 crore. Anything larger is almost certainly a misheard phone or account number. */
    private const val MAX_AMOUNT_MINOR = 1_00_00_000_00L

    // A number with optional grouping commas, decimals and a spoken multiplier.
    // Skips the parts of times ("3:30") and ordinals ("5th").
    private val numberRegex =
        Regex("""(?<![\d:.])(\d[\d,]*(?:\.\d+)?)(?![\d:])(?!(?:st|nd|rd|th)\b)(?:\s*(thousand|lakhs?|lacs?|k)\b)?""")
    private val currencyBefore = Regex("""(?:₹|\brs\.?|\binr)\s*$""")
    private val currencyAfter = Regex("""^\s*(?:rupees?|rs\b|inr\b|bucks\b)""")

    /** Words that are directly followed by the amount, e.g. "paid 200 for 2 samosas". */
    private val amountLeadWords = setOf(
        "add", "added", "paid", "pay", "spent", "spend", "gave", "received", "got", "earned",
        "withdrew", "withdraw", "credited", "debited", "expense", "income",
    )

    private class Candidate(val range: IntRange, val amountMinor: Long, val hasCurrency: Boolean, val afterLeadWord: Boolean)

    private val multipliers = mapOf(
        "thousand" to BigDecimal(1_000), "k" to BigDecimal(1_000),
        "lakh" to BigDecimal(1_00_000), "lakhs" to BigDecimal(1_00_000),
        "lac" to BigDecimal(1_00_000), "lacs" to BigDecimal(1_00_000),
    )

    private val explicitExpense = setOf("expense", "expenses")
    private val explicitIncome = setOf("income")
    private val expenseVerbs = setOf("spent", "spend", "paid", "pay", "bought", "buy", "debit", "debited", "gave")
    private val incomeWords = setOf(
        "received", "receive", "got", "credit", "credited", "earned",
        "withdrew", "withdraw", "withdrawn", "withdrawal", "atm", "salary", "refund", "gift",
    )

    /** Words that only steer parsing and shouldn't end up in the note. */
    private val fillerWords = setOf(
        "hey", "hi", "bixby", "please", "add", "added", "record", "note",
        "rupees", "rupee", "rs", "inr", "bucks",
        "expense", "expenses", "income", "cash", "book", "cashbook",
        "spent", "spend", "paid", "pay", "bought", "buy", "debit", "debited", "gave",
        "received", "receive", "got", "credit", "credited", "earned", "withdrew", "withdraw",
        "for", "on", "of", "as", "an", "a", "from", "to", "the", "in", "into", "my",
    )

    private val expenseCategories = linkedMapOf(
        "Food" to setOf(
            "food", "lunch", "dinner", "breakfast", "snack", "tea", "coffee", "chai", "samosa",
            "restaurant", "meal", "pizza", "burger", "swiggy", "zomato", "canteen",
        ),
        "Groceries" to setOf("grocery", "groceries", "vegetable", "milk", "fruit", "kirana", "sabzi", "bread", "egg"),
        "Transport" to setOf(
            "auto", "rickshaw", "taxi", "cab", "uber", "ola", "rapido", "bus", "train", "metro",
            "petrol", "diesel", "fuel", "parking", "toll",
        ),
        "Shopping" to setOf("shopping", "clothes", "shirt", "shoe", "amazon", "flipkart", "myntra"),
        "Bills" to setOf("bill", "electricity", "recharge", "rent", "wifi", "internet", "gas", "water", "emi"),
        "Health" to setOf("medicine", "doctor", "hospital", "pharmacy", "medical", "clinic", "tablet"),
        "Entertainment" to setOf("movie", "cinema", "netflix", "game", "party", "concert"),
        "Education" to setOf("fee", "fees", "tuition", "course", "stationery", "exam", "school", "college"),
    )

    private val incomeCategories = linkedMapOf(
        "ATM withdrawal" to setOf("atm", "withdrew", "withdraw", "withdrawn", "withdrawal"),
        "Salary" to setOf("salary", "wage", "wages", "stipend"),
        "Gift" to setOf("gift"),
        "Refund" to setOf("refund", "refunded", "cashback"),
    )

    /**
     * Returns null when no amount can be picked with confidence: none found, zero, too many
     * decimals, over ₹1 crore, or several numbers and nothing says which one is the amount.
     *
     * [forcedType] skips type detection, e.g. when the user corrects Spent ↔ Cash in;
     * the category is then picked for that type.
     */
    fun parse(text: String, forcedType: EntryType? = null): ParsedEntry? {
        val lower = text.lowercase().trim()
        val amount = pickAmount(lower) ?: return null
        val amountMinor = amount.amountMinor

        val rest = lower.removeRange(amount.range)
        val words = tokenize(rest)
        val type = forcedType ?: detectType(words, rest)
        val category = detectCategory(type, words)
        val note = words.filterNot { it in fillerWords }
            .joinToString(" ")
            .replaceFirstChar { it.uppercase() }

        return ParsedEntry(type, amountMinor, category, note)
    }

    /**
     * Picks the amount: a number marked as money ("200 rupees", "₹200", "2 thousand") wins;
     * otherwise the only number, or the one right after a verb like "paid". Ambiguous → null.
     */
    private fun pickAmount(text: String): Candidate? {
        val candidates = numberRegex.findAll(text).mapNotNull { match ->
            val amountMinor = toMinor(match.groupValues[1], match.groupValues[2]) ?: return@mapNotNull null
            val before = text.substring(0, match.range.first)
            val after = text.substring(match.range.last + 1)
            Candidate(
                range = match.range,
                amountMinor = amountMinor,
                hasCurrency = match.groupValues[2].isNotEmpty() ||
                    currencyBefore.containsMatchIn(before) || currencyAfter.containsMatchIn(after),
                afterLeadWord = tokenize(before).lastOrNull() in amountLeadWords,
            )
        }.toList()

        val withCurrency = candidates.filter { it.hasCurrency }
        return when {
            withCurrency.isNotEmpty() -> withCurrency.singleOrNull()
            candidates.size == 1 -> candidates.single()
            else -> candidates.filter { it.afterLeadWord }.singleOrNull()
        }
    }

    private fun toMinor(number: String, multiplier: String): Long? {
        val value = number.replace(",", "").toBigDecimalOrNull() ?: return null
        val scaled = (multipliers[multiplier]?.let(value::multiply) ?: value).stripTrailingZeros()
        if (scaled.signum() <= 0 || scaled.scale() > SCALE) return null
        val minor = try {
            scaled.movePointRight(SCALE).longValueExact()
        } catch (e: ArithmeticException) {
            return null
        }
        return minor.takeIf { it <= MAX_AMOUNT_MINOR }
    }

    private fun tokenize(text: String): List<String> =
        text.replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }

    private fun detectType(words: List<String>, text: String): EntryType = when {
        words.any { it in explicitExpense } -> EntryType.EXPENSE
        words.any { it in explicitIncome } || "cash in" in text -> EntryType.CASH_IN
        words.any { it in expenseVerbs } -> EntryType.EXPENSE
        words.any { it in incomeWords } -> EntryType.CASH_IN
        else -> EntryType.EXPENSE
    }

    private fun detectCategory(type: EntryType, words: List<String>): String {
        val candidates = if (type == EntryType.EXPENSE) expenseCategories else incomeCategories
        val stems = words.flatMap { listOf(it, it.removeSuffix("s")) }.toSet()
        return candidates.entries.firstOrNull { (_, keywords) -> keywords.any { it in stems } }?.key ?: "Other"
    }
}
