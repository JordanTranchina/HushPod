package app.hushpod.ui.dialog.bottomsheet.media

import app.hushpod.automute.dsp.AdPolicyMode
import app.hushpod.automute.dsp.AdSkipPlaybackObserver
import app.hushpod.automute.dsp.AdWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerRedesignTest {
    private val confirmed = AdWindow(startMs = 0L, endMs = 32_000L, confidence = 0.95f)
    private val suggested = AdWindow(startMs = 60_000L, endMs = 90_000L, confidence = 0.5f)
    private val ads = listOf(confirmed, suggested)

    private fun observer(policy: AdPolicyMode = AdPolicyMode.AUTO_SKIP) =
        AdSkipPlaybackObserver().apply { setEpisodeAds(ads, policy) }

    @Test
    fun `an ad that is skipped by itself is not offered for a manual skip`() {
        assertNull(manualSkipAdAt(ads, 1_000L, observer()))
    }

    @Test
    fun `a suggested ad is offered for a manual skip`() {
        assertEquals(suggested, manualSkipAdAt(ads, 61_000L, observer()))
    }

    @Test
    fun `after undo the ad is offered for a manual skip`() {
        val observer = observer().apply { bypassAd(confirmed.startMs) }
        assertEquals(confirmed, manualSkipAdAt(ads, 1_000L, observer))
    }

    @Test
    fun `with automatic skipping off every ad is offered`() {
        assertEquals(confirmed, manualSkipAdAt(ads, 1_000L, observer(AdPolicyMode.MARK_ONLY)))
    }

    @Test
    fun `an ad that playback has not loaded yet is offered`() {
        assertEquals(confirmed, manualSkipAdAt(ads, 1_000L, AdSkipPlaybackObserver()))
    }

    @Test
    fun `each chapter start splits the track, and the first chapter at zero does not`() {
        assertEquals(
            listOf(0f to 49f, 51f to 100f),
            chapterTrackSegments(listOf(0L, 5_000L), durationMs = 10_000L, width = 100f, gap = 2f, minSegment = 5f)
        )
    }

    @Test
    fun `chapters too short to draw get no gap of their own`() {
        assertEquals(
            listOf(0f to 49f, 51f to 100f),
            chapterTrackSegments(
                listOf(0L, 100L, 5_000L, 5_200L, 9_900L),
                durationMs = 10_000L, width = 100f, gap = 2f, minSegment = 5f
            )
        )
    }

    @Test
    fun `without chapters or duration the track is one piece`() {
        assertEquals(listOf(0f to 100f), chapterTrackSegments(emptyList(), 10_000L, 100f, 2f, 5f))
        assertEquals(listOf(0f to 100f), chapterTrackSegments(listOf(5_000L), 0L, 100f, 2f, 5f))
    }

    @Test
    fun `the skipped message names the advertiser only when it is known`() {
        assertEquals("Skipped ad", skippedMessage(formatAdDisplayLabel(confirmed)))
        assertEquals("Skipped Acme Shoes", skippedMessage(formatAdDisplayLabel(confirmed.copy(label = "Acme Shoes"))))
    }
}
