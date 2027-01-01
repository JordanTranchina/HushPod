package app.hushpod.ui.route.home

import app.hushpod.ui.component.model.episode.episodeRowStateDescription
import app.hushpod.ui.dialog.deleteConfirmationBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HomeCopyTest {

    @Test
    fun `mark all as played names the count`() {
        assertEquals(
            "This archives 3 episodes of Radiolab.",
            markAllPlayedConfirmText("Radiolab", 3)
        )
        assertEquals(
            "This archives 1 episode of Radiolab.",
            markAllPlayedConfirmText("Radiolab", 1)
        )
        assertEquals(
            "This archives every episode of Radiolab.",
            markAllPlayedConfirmText("Radiolab", 0)
        )
    }

    @Test
    fun `unsubscribe names the count`() {
        assertEquals(
            "You have 2 unarchived episodes of this podcast. New episodes will stop arriving. Downloads and history are kept.",
            unsubscribeConfirmText(2)
        )
        assertEquals(
            "You have no unarchived episodes of this podcast. New episodes will stop arriving. Downloads and history are kept.",
            unsubscribeConfirmText(0)
        )
    }

    @Test
    fun `copy says played, not listened`() {
        listOf(
            markAllPlayedConfirmText("X", 4),
            unsubscribeConfirmText(4)
        ).forEach { assertFalse(it, it.contains("listened", ignoreCase = true)) }
    }

    @Test
    fun `episode row state description`() {
        assertEquals(
            "Archived, downloaded, HushPod ready",
            episodeRowStateDescription(
                isPlayed = true, hasProgress = false, isInQueue = false,
                isDownloaded = true, isDownloading = false, downloadFailed = false,
                isProcessed = true, isAnalyzing = false, isPlayingNow = false
            )
        )
        assertEquals(
            "In progress, in Up Next, downloading",
            episodeRowStateDescription(
                isPlayed = false, hasProgress = true, isInQueue = true,
                isDownloaded = false, isDownloading = true, downloadFailed = false,
                isProcessed = false, isAnalyzing = false, isPlayingNow = false
            )
        )
        assertEquals(
            "Playing, HushPod processing",
            episodeRowStateDescription(
                isPlayed = false, hasProgress = true, isInQueue = false,
                isDownloaded = false, isDownloading = false, downloadFailed = false,
                isProcessed = false, isAnalyzing = true, isPlayingNow = true
            )
        )
        assertEquals(
            "Unarchived",
            episodeRowStateDescription(
                isPlayed = false, hasProgress = false, isInQueue = false,
                isDownloaded = false, isDownloading = false, downloadFailed = false,
                isProcessed = false, isAnalyzing = false, isPlayingNow = false
            )
        )
    }

    @Test
    fun `delete dialog body`() {
        assertEquals("“My list” will be deleted. All data will be lost.", deleteConfirmationBody("My list", "All data will be lost."))
        assertEquals("Extra only.", deleteConfirmationBody(" ", "Extra only."))
        assertEquals("“Ep” will be deleted.", deleteConfirmationBody("Ep", ""))
    }
}
