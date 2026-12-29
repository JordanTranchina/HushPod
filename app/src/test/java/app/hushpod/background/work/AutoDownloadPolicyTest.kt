package app.hushpod.background.work

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoDownloadPolicyTest {

    private fun enabled(all: Boolean, own: Boolean, excluded: Set<String> = emptySet()) =
        AutoDownloadPolicy.isEnabled("a", allPodcasts = all, excludedOrigins = excluded, podcastSwitch = own)

    @Test
    fun `all podcasts includes one whose own switch was never turned on`() {
        assertTrue(enabled(all = true, own = false))
        assertTrue(enabled(all = true, own = false, excluded = setOf("b")))
    }

    @Test
    fun `an excluded podcast stays out of all podcasts`() {
        assertFalse(enabled(all = true, own = true, excluded = setOf("a")))
    }

    @Test
    fun `with all podcasts off only the podcast's own switch counts`() {
        assertTrue(enabled(all = false, own = true, excluded = setOf("a")))
        assertFalse(enabled(all = false, own = false))
    }

    @Test
    fun `a refresh picks only the newest episodes`() {
        assertEquals(listOf(3L, 2L, 1L), AutoDownloadPolicy.pick(listOf(2L, 3L, 1L)) { it })
        assertEquals((100L downTo 91L).toList(), AutoDownloadPolicy.pick((1L..100L).toList()) { it })
    }
}
