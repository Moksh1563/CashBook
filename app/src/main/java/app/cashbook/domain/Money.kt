package app.cashbook.domain

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

object Money {
    private const val SCALE = 2

    /** Parses input like "120", "99.5" or "1,250.75" into minor units. Null if invalid or not positive. */
    fun parse(input: String): Long? {
        val cleaned = input.trim().replace(",", "")
        val value = cleaned.toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0 || value.scale() > SCALE) return null
        return try {
            value.movePointRight(SCALE).longValueExact()
        } catch (e: ArithmeticException) {
            null
        }
    }

    /** Minor units back to an editable string, e.g. 12050 -> "120.5". */
    fun toInput(minor: Long): String =
        BigDecimal.valueOf(minor, SCALE).stripTrailingZeros().toPlainString()

    fun format(minor: Long, locale: Locale = Locale.getDefault()): String {
        val currency = NumberFormat.getCurrencyInstance(locale)
        val formatter = if (currency.currency?.currencyCode == "XXX") {
            // A locale without a country has no currency; fall back to a plain number.
            NumberFormat.getNumberInstance(locale).apply {
                minimumFractionDigits = SCALE
                maximumFractionDigits = SCALE
            }
        } else {
            currency
        }
        return formatter.format(BigDecimal.valueOf(minor, SCALE))
    }
}
