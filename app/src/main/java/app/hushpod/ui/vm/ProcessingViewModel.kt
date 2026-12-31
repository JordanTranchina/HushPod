package app.hushpod.ui.vm

import android.content.Context
import androidx.compose.foundation.lazy.LazyListState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hushpod.api.db.AppDatabase
import app.hushpod.automute.storage.AutoMuteDatabase
import app.hushpod.automute.worker.EpisodeAnalysisWorker
import app.hushpod.background.HushCastEngineBridge
import app.hushpod.ui.hushcast.HushCastAnalyze
import app.hushpod.ui.route.processing.ProcessingSections
import app.hushpod.ui.route.processing.buildProcessingSections
import app.hushpod.ui.route.processing.observeProcessingJobs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The Processing tab: which episodes were processed, are in process, or wait for it. */
@OptIn(ExperimentalCoroutinesApi::class)
class ProcessingViewModel(
    context: Context,
    private val db: AppDatabase
) : ViewModel() {

    val lazyListState = LazyListState()

    private val appContext = context.applicationContext
    private val autoMuteDao = AutoMuteDatabase.getInstance(appContext).dao()
    private val whileShown = SharingStarted.WhileSubscribed(5_000L)

    private val statuses = autoMuteDao.observeAllStatuses()
        .map { list -> list.associateBy { it.episodeId } }
        .shareIn(viewModelScope, whileShown, replay = 1)

    private val jobs = observeProcessingJobs(appContext).shareIn(viewModelScope, whileShown, replay = 1)

    private val episodes = combine(statuses, jobs) { statuses, jobs -> statuses.keys + jobs.analysis.keys }
        .distinctUntilChanged()
        .flatMapLatest { ids ->
            if (ids.isEmpty()) flowOf(emptyList()) else db.podcastEpisodes().observeProcessingEpisodes(ids.toList())
        }
        .distinctUntilChanged()

    /** Null until the first load is complete. */
    val sections: StateFlow<ProcessingSections?> = combine(
        episodes,
        statuses,
        EpisodeAnalysisWorker.currentRun,
        jobs,
        autoMuteDao.observeAdTotals().map { list -> list.associateBy { it.episodeId } }
    ) { episodes, statuses, run, jobs, ads ->
        buildProcessingSections(episodes, statuses, run, jobs, ads, System.currentTimeMillis())
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, whileShown, null)

    fun cancel(episodeId: String) {
        viewModelScope.launch { HushCastAnalyze.cancel(appContext, episodeId) }
    }

    fun retry(episodeId: String) {
        viewModelScope.launch {
            HushCastAnalyze.retryHeldCheck(appContext, db, episodeId, HushCastEngineBridge.defaultActionMode)
        }
    }
}
