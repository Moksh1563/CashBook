package app.cashbook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class MoneyTest {
    @Test
    fun `parses whole and decimal amounts into minor units`() {
        assertEquals(12000L, Money.parse("120"))
        assertEquals(9950L, Money.parse("99.5"))
        assertEquals(125075L, Money.parse(" 1,250.75 "))
    }

    @Test
    fun `rejects empty, zero, negative, garbage and too many decimals`() {
        listOf("", "  ", "0", "-5", "abc", "1.234", "1.2.3").forEach {
            assertNull("expected null for [$it]", Money.parse(it))
        }
    }

    @Test
    fun `round trips through input string`() {
        assertEquals("120.5", Money.toInput(12050))
        assertEquals("7", Money.toInput(700))
        assertEquals(12050L, Money.parse(Money.toInput(12050)))
    }

    @Test
    fun `formats with currency symbol`() {
        assertEquals("$1,234.50", Money.format(123450, Locale.US))
    }

    @Test
    fun `formats plain number when locale has no currency`() {
        assertEquals("1,234.50", Money.format(123450, Locale.ENGLISH))
    }
}
