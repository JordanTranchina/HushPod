package app.hushpod.ui.route.processing

import app.hushpod.api.db.model.ProcessingEpisode
import app.hushpod.automute.dsp.ReadinessBadge
import app.hushpod.automute.storage.EpisodeAdTotal
import app.hushpod.automute.storage.EpisodeAnalysisStatusEntity
import app.hushpod.automute.worker.AnalysisRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingSectionsTest {

    private val now = 1_000_000L

    private fun status(
        badge: ReadinessBadge,
        percent: Int = 0,
        error: String? = null,
        updatedAt: Long = 0L,
        id: String = "a"
    ) = EpisodeAnalysisStatusEntity(
        episodeId = id, badge = badge.name, progressPercent = percent, errorMessage = error, updatedAt = updatedAt
    )

    private fun state(
        status: EpisodeAnalysisStatusEntity?,
        run: AnalysisRun? = null,
        jobs: ProcessingJobs = ProcessingJobs()
    ) = processingState("a", status, run, jobs, now)

    @Test
    fun `only the episode that has the analyzer is in process`() {
        val jobs = ProcessingJobs(analysis = mapOf("a" to false, "b" to false))
        val analyzing = status(ReadinessBadge.ANALYZING, 30)
        assertEquals(ProcessingState.Running(30, onWorker = false), state(analyzing, AnalysisRun("a", 30), jobs))
        assertEquals(ProcessingState.Waiting(forCharger = false), state(analyzing, AnalysisRun("b", 30), jobs))
    }

    @Test
    fun `the ad scan after the words are ready is still in process`() {
        assertEquals(
            ProcessingState.Running(72, onWorker = false),
            state(status(ReadinessBadge.WORD_MUTE_READY, 72), AnalysisRun("a", 72))
        )
    }

    @Test
    fun `a queued job without a status waits, also for the charger`() {
        assertEquals(
            ProcessingState.Waiting(forCharger = true),
            state(null, jobs = ProcessingJobs(analysis = mapOf("a" to true)))
        )
    }

    @Test
    fun `a processed episode stays processed while a new scan waits`() {
        assertEquals(
            ProcessingState.Done(adsChecked = true),
            state(status(ReadinessBadge.READY, 100), jobs = ProcessingJobs(analysis = mapOf("a" to true)))
        )
    }

    @Test
    fun `a job on the user's worker shows its progress`() {
        val running = ProcessingJobs(downloads = mapOf("a" to true))
        assertEquals(
            ProcessingState.Running(40, onWorker = true),
            state(status(ReadinessBadge.ANALYZING, 40), jobs = running)
        )
        assertEquals(
            ProcessingState.Waiting(forCharger = false),
            state(status(ReadinessBadge.ANALYZING, 0), jobs = running)
        )
    }

    @Test
    fun `an analysis without a job has failed, but not in its first seconds`() {
        assertEquals(ProcessingState.Failed(null), state(status(ReadinessBadge.ANALYZING, 40)))
        assertEquals(
            ProcessingState.Waiting(forCharger = false),
            state(status(ReadinessBadge.ANALYZING, updatedAt = now - 1_000L))
        )
    }

    @Test
    fun `errors, words only and cancelled episodes`() {
        assertEquals(ProcessingState.Failed("x"), state(status(ReadinessBadge.NOT_PROCESSED, error = "x")))
        assertEquals(ProcessingState.Failed("x"), state(status(ReadinessBadge.WORD_MUTE_READY, 100, "x")))
        assertEquals(ProcessingState.Done(adsChecked = false), state(status(ReadinessBadge.WORD_MUTE_READY, 100)))
        assertEquals(
            ProcessingState.Failed("AI models missing."),
            state(status(ReadinessBadge.NOT_PROCESSED, error = "[Starting] IllegalStateException: AI models missing."))
        )
        assertNull(state(status(ReadinessBadge.NOT_PROCESSED)))
        assertNull(state(null))
    }

    @Test
    fun `processed episodes are one list, the newest result first`() {
        fun episode(id: String, origin: String) = ProcessingEpisode(id, "Episode $id", origin, "Podcast $origin", null, 0L)
        val sections = buildProcessingSections(
            episodes = listOf(episode("a", "p"), episode("b", "q"), episode("c", "p")),
            statuses = listOf(
                status(ReadinessBadge.READY, 100, updatedAt = 1, id = "a"),
                status(ReadinessBadge.READY, 100, updatedAt = 2, id = "b"),
                status(ReadinessBadge.READY, 100, updatedAt = 3, id = "c")
            ).associateBy { it.episodeId },
            run = null,
            jobs = ProcessingJobs(),
            ads = mapOf("a" to EpisodeAdTotal("a", 2, 60_000L), "c" to EpisodeAdTotal("c", 3, 90_000L)),
            nowMs = now
        )
        assertEquals(listOf("c", "b", "a"), sections.processed.map { it.episode.id })
        assertEquals(listOf(3, 0, 2), sections.processed.map { it.adCount })
        assertTrue(sections.running.isEmpty() && sections.waiting.isEmpty() && sections.failed.isEmpty())
    }

    @Test
    fun `the length of the ads has seconds`() {
        assertEquals("45s", formatAdTime(45_000L))
        assertEquals("3m", formatAdTime(180_000L))
        assertEquals("3m 42s", formatAdTime(222_000L))
        assertEquals("1h 5m", formatAdTime(3_900_000L))
    }
}
