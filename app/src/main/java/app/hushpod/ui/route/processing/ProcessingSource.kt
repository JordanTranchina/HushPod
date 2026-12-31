package app.hushpod.ui.route.processing

import android.content.Context
import android.os.BatteryManager
import androidx.work.WorkInfo
import androidx.work.WorkManager
import app.hushpod.automute.storage.AutoMuteDatabase
import app.hushpod.automute.storage.EpisodeAdTotal
import app.hushpod.automute.worker.EpisodeAnalysisWorker
import app.hushpod.background.worker.PodcastEpisodeDownloadWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/** The scan of one episode. */
data class EpisodeScan(
    /** Null when the episode is not processed. */
    val state: ProcessingState?,
    val ads: EpisodeAdTotal?
)

internal fun observeEpisodeScan(context: Context, episodeId: String): Flow<EpisodeScan> {
    val dao = AutoMuteDatabase.getInstance(context.applicationContext).dao()
    // The jobs load slowly, and a processed episode does not need them.
    val jobsOrNull: Flow<ProcessingJobs?> = observeProcessingJobs(context.applicationContext)
        .map<ProcessingJobs, ProcessingJobs?> { it }
        .onStart { emit(null) }
    return combine(
        dao.observeStatus(episodeId),
        EpisodeAnalysisWorker.currentRun,
        jobsOrNull,
        dao.observeAdTotal(episodeId)
    ) { status, run, jobs, ads ->
        val state = processingState(episodeId, status, run, jobs ?: ProcessingJobs(), System.currentTimeMillis())
        val known = jobs != null || state is ProcessingState.Running || state == ProcessingState.Done(adsChecked = true)
        if (known) EpisodeScan(state, ads) else null
    }.filterNotNull().distinctUntilChanged().flowOn(Dispatchers.Default)
}

internal fun observeProcessingJobs(appContext: Context): Flow<ProcessingJobs> {
    val workManager = WorkManager.getInstance(appContext)
    return combine(
        workManager.getWorkInfosByTagFlow(EpisodeAnalysisWorker.ANALYSIS_QUEUE_NAME),
        workManager.getWorkInfosByTagFlow(PodcastEpisodeDownloadWorker::class.java.name)
    ) { analysis, downloads ->
        val charging = appContext.getSystemService(BatteryManager::class.java)?.isCharging == true
        ProcessingJobs(
            analysis = analysis
                .filter { EpisodeAnalysisWorker.REALIGN_TAG !in it.tags }
                .unfinishedByEpisode("episode:") {
                    it.state != WorkInfo.State.RUNNING && it.constraints.requiresCharging() && !charging
                },
            downloads = downloads.unfinishedByEpisode(PodcastEpisodeDownloadWorker.EPISODE_TAG_PREFIX) {
                it.state == WorkInfo.State.RUNNING
            }
        )
    }.distinctUntilChanged()
}

private fun List<WorkInfo>.unfinishedByEpisode(
    tagPrefix: String,
    value: (WorkInfo) -> Boolean
): Map<String, Boolean> = filter { !it.state.isFinished }
    .mapNotNull { info ->
        val tag = info.tags.firstOrNull { it.startsWith(tagPrefix) } ?: return@mapNotNull null
        tag.removePrefix(tagPrefix) to value(info)
    }
    .toMap()
