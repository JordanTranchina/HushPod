package app.hushpod.ui.route.processing

import app.hushpod.api.db.model.ProcessingEpisode
import app.hushpod.automute.dsp.ReadinessBadge
import app.hushpod.automute.storage.EpisodeAdTotal
import app.hushpod.automute.storage.EpisodeAnalysisStatusEntity
import app.hushpod.automute.worker.AnalysisRun

sealed interface ProcessingState {
    /** Under analysis now, on this phone or on the user's own worker. */
    data class Running(val percent: Int, val onWorker: Boolean) : ProcessingState
    data class Waiting(val forCharger: Boolean) : ProcessingState

    /** [reason] is null when the analysis stopped and left no message. */
    data class Failed(val reason: String?) : ProcessingState

    /** [adsChecked] is false when only the words were checked. */
    data class Done(val adsChecked: Boolean) : ProcessingState
}

data class ProcessingItem(
    val episode: ProcessingEpisode,
    val state: ProcessingState,
    val adCount: Int = 0,
    val adTotalMs: Long = 0L,
    val updatedAt: Long = 0L
)

data class ProcessedPodcast(
    val origin: String,
    val title: String,
    val imageUrl: String?,
    /** Newest result first. */
    val episodes: List<ProcessingItem>
) {
    val adCount: Int = episodes.sumOf { it.adCount }
    val anyAdsChecked: Boolean = episodes.any { (it.state as? ProcessingState.Done)?.adsChecked == true }
}

data class ProcessingSections(
    val running: List<ProcessingItem> = emptyList(),
    val waiting: List<ProcessingItem> = emptyList(),
    val failed: List<ProcessingItem> = emptyList(),
    val processed: List<ProcessedPodcast> = emptyList()
) {
    val isEmpty: Boolean
        get() = running.isEmpty() && waiting.isEmpty() && failed.isEmpty() && processed.isEmpty()
}

/** The unfinished jobs, by episode id. */
data class ProcessingJobs(
    /** Analysis on this phone; the value is true when the job waits for the charger. */
    val analysis: Map<String, Boolean> = emptyMap(),
    /** Downloads, which also carry the jobs of the user's own worker; the value is true when it runs. */
    val downloads: Map<String, Boolean> = emptyMap()
)

/** A new job writes its status a moment before WorkManager knows the job. */
internal const val NEW_JOB_GRACE_MS = 30_000L

/** Null for an episode that has nothing to show, such as one that the user cancelled. */
internal fun processingState(
    episodeId: String,
    status: EpisodeAnalysisStatusEntity?,
    run: AnalysisRun?,
    jobs: ProcessingJobs,
    nowMs: Long
): ProcessingState? {
    if (run?.episodeId == episodeId) return ProcessingState.Running(run.percent, onWorker = false)

    val badge = status?.badge
    // A processed episode can wait for a new scan with a newer app version. Its results stay in use.
    if (badge == ReadinessBadge.READY.name) return ProcessingState.Done(adsChecked = true)

    jobs.analysis[episodeId]?.let { return ProcessingState.Waiting(forCharger = it) }

    val error = status?.errorMessage?.takeIf { it.isNotBlank() }
    return when (badge) {
        ReadinessBadge.ANALYZING.name -> {
            val downloadRuns = jobs.downloads[episodeId]
            when {
                downloadRuns == true && status.progressPercent > 0 ->
                    ProcessingState.Running(status.progressPercent.coerceIn(0, 100), onWorker = true)
                downloadRuns != null -> ProcessingState.Waiting(forCharger = false)
                nowMs - status.updatedAt < NEW_JOB_GRACE_MS -> ProcessingState.Waiting(forCharger = false)
                else -> ProcessingState.Failed(error)
            }
        }
        ReadinessBadge.WORD_MUTE_READY.name ->
            if (error != null) ProcessingState.Failed(error) else ProcessingState.Done(adsChecked = false)
        else -> error?.let { ProcessingState.Failed(it) }
    }
}

internal fun buildProcessingSections(
    episodes: List<ProcessingEpisode>,
    statuses: Map<String, EpisodeAnalysisStatusEntity>,
    run: AnalysisRun?,
    jobs: ProcessingJobs,
    ads: Map<String, EpisodeAdTotal>,
    nowMs: Long
): ProcessingSections {
    val items = episodes.mapNotNull { episode ->
        val status = statuses[episode.id]
        val state = processingState(episode.id, status, run, jobs, nowMs) ?: return@mapNotNull null
        val adTotal = ads[episode.id]
        ProcessingItem(
            episode = episode,
            state = state,
            adCount = adTotal?.adCount ?: 0,
            adTotalMs = adTotal?.totalMs ?: 0L,
            updatedAt = status?.updatedAt ?: 0L
        )
    }.sortedWith(compareByDescending<ProcessingItem> { it.updatedAt }.thenBy { it.episode.title })

    return ProcessingSections(
        running = items.filter { it.state is ProcessingState.Running },
        // The title keeps the order still: a status update must not move the rows.
        waiting = items.filter { it.state is ProcessingState.Waiting }
            .sortedWith(compareBy({ it.episode.podcastTitle }, { it.episode.title })),
        failed = items.filter { it.state is ProcessingState.Failed },
        processed = items.filter { it.state is ProcessingState.Done }
            .groupBy { it.episode.origin }
            .map { (origin, done) ->
                ProcessedPodcast(
                    origin = origin,
                    title = done.first().episode.podcastTitle,
                    imageUrl = done.first().episode.imageUrl,
                    episodes = done
                )
            }
    )
}
