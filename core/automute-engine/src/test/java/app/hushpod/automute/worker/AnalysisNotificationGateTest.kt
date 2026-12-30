package app.hushpod.automute.worker

import org.junit.Assert.assertEquals
import org.junit.Test

class AnalysisNotificationGateTest {
    private var stopped = false
    private var now = 10_000L
    private var posts = 0
    private val gate = AnalysisNotificationGate(isStopped = { stopped }, clock = { now })

    @Test
    fun `progress after a stop is not posted`() {
        gate.post { posts++ }
        stopped = true
        gate.post { posts++ }
        assertEquals(1, posts)
    }

    @Test
    fun `a failed post does not stop the analysis`() {
        gate.post { error("foreground start not allowed") }
        gate.post { posts++ }
        assertEquals(1, posts)
    }

    @Test
    fun `the worker waits only for a recent post`() {
        assertEquals(0L, gate.settleDelayMs())
        gate.post { posts++ }
        now += 200
        assertEquals(AnalysisNotificationGate.SETTLE_MS - 200, gate.settleDelayMs())
        now += 5_000
        assertEquals(0L, gate.settleDelayMs())
    }
}
