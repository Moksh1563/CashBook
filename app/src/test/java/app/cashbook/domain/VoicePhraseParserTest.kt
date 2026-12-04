package app.cashbook.domain

import app.cashbook.data.EntryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoicePhraseParserTest {

    private fun parse(text: String, forcedType: EntryType? = null) = VoicePhraseParser.parse(text, forcedType)

    @Test
    fun `forced cash in overrides detected expense and re-picks category`() {
        assertEquals(
            ParsedEntry(EntryType.CASH_IN, 2000_00, "Salary", "Maid salary"),
            parse("expense 2000 rupees for maid salary", EntryType.CASH_IN),
        )
    }

    @Test
    fun `forced expense overrides detected income and re-picks category`() {
        assertEquals(
            ParsedEntry(EntryType.EXPENSE, 500_00, "Food", "Lunch"),
            parse("received 500 for lunch", EntryType.EXPENSE),
        )
    }

    @Test
    fun `expense with rupees and for-detail`() {
        assertEquals(
            ParsedEntry(EntryType.EXPENSE, 500_00, "Food", "Lunch"),
            parse("500 rupees expense for lunch"),
        )
    }

    @Test
    fun `spent verb with on-detail picks transport`() {
        assertEquals(
            ParsedEntry(EntryType.EXPENSE, 120_00, "Transport", "Auto"),
            parse("spent 120 on auto"),
        )
    }

    @Test
    fun `received salary is income in Salary category`() {
        assertEquals(
            ParsedEntry(EntryType.CASH_IN, 2000_00, "Salary", "Salary"),
            parse("received 2000 salary"),
        )
    }

    @Test
    fun `explicit income word wins and unknown detail goes to Other`() {
        assertEquals(
            ParsedEntry(EntryType.CASH_IN, 750_00, "Other", "Selling old phone"),
            parse("add 750 rupees as income from selling old phone"),
        )
    }

    @Test
    fun `explicit expense word beats income-looking words`() {
        val parsed = parse("expense 300 rupees for maid salary")
        assertEquals(EntryType.EXPENSE, parsed?.type)
        assertEquals("Maid salary", parsed?.note)
    }

    @Test
    fun `strips assistant and app name filler`() {
        assertEquals(
            ParsedEntry(EntryType.EXPENSE, 45_00, "Food", "Tea and samosa"),
            parse("Hey Bixby add 45 rupees expense for tea and samosa in Cash Book"),
        )
    }

    @Test
    fun `understands currency symbols, commas and decimals`() {
        assertEquals(1250_50L, parse("paid ₹1,250.50 for electricity bill")?.amountMinor)
        assertEquals(99_00L, parse("rs 99 for milk")?.amountMinor)
        assertEquals(1_00_000_00L, parse("received rs. 1,00,000 from atm")?.amountMinor)
    }

    @Test
    fun `understands thousand and lakh multipliers`() {
        assertEquals(2000_00L, parse("received 2 thousand gift")?.amountMinor)
        assertEquals(1_50_000_00L, parse("received 1.5 lakh salary")?.amountMinor)
    }

    @Test
    fun `atm withdrawal is cash in`() {
        val parsed = parse("withdrew 3000 from atm")
        assertEquals(EntryType.CASH_IN, parsed?.type)
        assertEquals("ATM withdrawal", parsed?.category)
    }

    @Test
    fun `no detail gives empty note and Other`() {
        assertEquals(
            ParsedEntry(EntryType.EXPENSE, 200_00, "Other", ""),
            parse("200 rupees expense"),
        )
    }

    @Test
    fun `number next to rupees wins over a count in the detail`() {
        assertEquals(
            ParsedEntry(EntryType.EXPENSE, 200_00, "Food", "2 samosas"),
            parse("2 samosas for 200 rupees"),
        )
    }

    @Test
    fun `number after the verb wins over a count in the detail`() {
        assertEquals(
            ParsedEntry(EntryType.EXPENSE, 200_00, "Food", "2 samosas"),
            parse("paid 200 for 2 samosas"),
        )
    }

    @Test
    fun `ignores times and ordinals`() {
        assertEquals(200_00L, parse("at 3:30 spent 200")?.amountMinor)
        assertEquals(150_00L, parse("spent 150 at 5th floor canteen")?.amountMinor)
    }

    @Test
    fun `refuses to guess between two unmarked numbers`() {
        assertNull(parse("paid for 2 samosas 200"))
        assertNull(parse("200 rupees and 300 rupees"))
    }

    @Test
    fun `rejects implausibly large amounts like phone numbers`() {
        assertNull(parse("9876543210"))
    }

    @Test
    fun `returns null when there is no usable amount`() {
        assertNull(parse("expense for lunch"))
        assertNull(parse(""))
        assertNull(parse("0 rupees for lunch"))
    }
}
