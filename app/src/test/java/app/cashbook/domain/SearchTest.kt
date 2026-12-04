package app.cashbook.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchTest {
    @Test
    fun `wraps text in wildcards for a contains match`() {
        assertEquals("%lunch%", Search.likePattern("lunch"))
    }

    @Test
    fun `escapes like wildcards and the escape character`() {
        assertEquals("""%50\% off\_sale\\x%""", Search.likePattern("""50% off_sale\x"""))
    }

    @Test
    fun `trims the query`() {
        assertEquals("%auto%", Search.likePattern("  auto "))
    }

    @Test
    fun `numeric query also matches the exact amount`() {
        assertEquals(500_00L, Search.amountMinor("500"))
        assertEquals(1250_50L, Search.amountMinor("1,250.50"))
        assertNull(Search.amountMinor("lunch"))
    }
}
