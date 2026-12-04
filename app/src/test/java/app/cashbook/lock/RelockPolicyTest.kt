package app.cashbook.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelockPolicyTest {
    @Test
    fun `does not relock when the app never went to the background`() {
        assertFalse(RelockPolicy.shouldRelock(backgroundedAtMs = null, nowMs = 1_000_000))
    }

    @Test
    fun `does not relock after a quick switch`() {
        assertFalse(RelockPolicy.shouldRelock(backgroundedAtMs = 100_000, nowMs = 129_999))
    }

    @Test
    fun `relocks after thirty seconds away`() {
        assertTrue(RelockPolicy.shouldRelock(backgroundedAtMs = 100_000, nowMs = 130_000))
    }
}
