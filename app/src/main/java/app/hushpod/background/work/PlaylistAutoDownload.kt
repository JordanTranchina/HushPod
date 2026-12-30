package app.hushpod.background.work

import android.content.Context
import android.util.Log
import app.hushpod.SettingsRepository
import app.hushpod.api.db.dao.PlaylistDownloadCandidate
import app.hushpod.manager.DatabaseManager
import app.hushpod.manager.DownloadManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

/** Decides which episodes of the playlists HushPod downloads by itself. */
object PlaylistAutoDownloadPolicy {

    /** @property handled the "listId:episodeId" keys that must not be queued again. */
    data class Plan(val downloads: List<String>, val handled: Set<String>)

    fun key(listId: Int, episodeId: String) = "$listId:$episodeId"

    /**
     * Picks the first unplayed episodes of each playlist, up to the playlist's own limit.
     *
     * An episode is handled once per playlist. Without that, an episode whose download the user
     * deletes would come straight back.
     *
     * @param unplayed the unplayed episodes of the playlists, in playlist order.
     */
    fun plan(
        unplayed: List<PlaylistDownloadCandidate>,
        limits: Map<Int, Int>,
        handled: Set<String>
    ): Plan {
        val next = unplayed.groupBy { it.listId }
            .flatMap { (listId, episodes) -> episodes.take(limits[listId] ?: 0) }
        val stillListed = unplayed.mapTo(HashSet()) { key(it.listId, it.episodeId) }
        return Plan(
            downloads = next
                .filter { !it.hasDownload && key(it.listId, it.episodeId) !in handled }
                .map { it.episodeId }
                .distinct(),
            handled = handled.intersect(stillListed) + next.map { key(it.listId, it.episodeId) }
        )
    }
}

/**
 * Keeps the first unplayed episodes of the playlists that have auto-download on downloaded (and
 * scanned). It watches the playlists, so an episode that is added, moved up, or next in line after
 * a played one is picked up from any screen.
 */
object PlaylistAutoDownload {

    private const val TAG = "PlaylistAutoDownload"
    private const val SETTLE_MS = 2_000L
    private const val RETRY_MS = 60_000L

    @OptIn(ExperimentalCoroutinesApi::class)
    fun start(context: Context, settingsRepository: SettingsRepository, scope: CoroutineScope) {
        val appCtx = context.applicationContext
        val behavior = settingsRepository.behavior
        scope.launch {
            behavior.autoDownloadPlaylists
                .distinctUntilChanged()
                .flatMapLatest { limits ->
                    if (limits.isEmpty()) {
                        flowOf(null)
                    } else {
                        DatabaseManager.build(appCtx).listItems()
                            .observeUnplayedEpisodes(limits.keys.toList())
                            .distinctUntilChanged()
                            .map { limits to it }
                    }
                }
                .retryWhen { cause, _ ->
                    if (cause is CancellationException) return@retryWhen false
                    Log.w(TAG, "Could not read the playlists", cause)
                    delay(RETRY_MS)
                    true
                }
                .collectLatest { state ->
                    val (limits, unplayed) = state ?: return@collectLatest
                    // Several edits in a row (a drag, "add all") count as one.
                    delay(SETTLE_MS)
                    val handled = behavior.autoDownloadPlaylistsHandled.first()
                    val plan = PlaylistAutoDownloadPolicy.plan(unplayed, limits, handled)
                    if (plan.handled != handled) behavior.setAutoDownloadPlaylistsHandled(plan.handled)
                    val db = DatabaseManager.build(appCtx)
                    // In its own job: a change in the playlist must not stop it halfway.
                    scope.launch {
                        plan.downloads.forEach { episodeId ->
                            try {
                                DownloadManager.downloadEpisode(
                                    context = appCtx,
                                    db = db,
                                    episodeId = episodeId,
                                    auto = true
                                )
                            } catch (c: CancellationException) {
                                throw c
                            } catch (e: Exception) {
                                Log.w(TAG, "Could not queue $episodeId", e)
                            }
                        }
                    }
                }
        }
    }
}
