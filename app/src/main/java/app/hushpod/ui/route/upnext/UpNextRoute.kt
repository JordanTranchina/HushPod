package app.hushpod.ui.route.upnext

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeModel
import app.hushpod.ui.component.ui.UiTopBar
import app.hushpod.ui.dialog.bottomsheet.media.UpNextClearAction
import app.hushpod.ui.dialog.bottomsheet.media.UpNextQueueList
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.vm.MediaPlayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Up Next tab: the same queue as the player's Up Next sheet, as a full screen. */
@Composable
fun UpNextRoute(
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit
) {
    val scope = rememberCoroutineScope()
    val db = LocalDatabase.current
    val playerVm = viewModel<MediaPlayerViewModel>()

    Scaffold(
        topBar = {
            UiTopBar(
                title = stringResource(R.string.route_up_next),
                actions = { UpNextClearAction() }
            )
        }
    ) { inset ->
        UpNextQueueList(
            modifier = Modifier
                .padding(inset)
                .fillMaxSize(),
            showMiniPlayerSpacer = true,
            onOpenPlayer = playerVm::openPlayer,
            onOpenEpisode = { _, episodeId ->
                scope.launch {
                    val bundle = withContext(Dispatchers.IO) {
                        db.podcastEpisodes().getSyncNullable(episodeId)
                    }
                    if (bundle != null) onClickEpisode(bundle.episode)
                }
            }
        )
    }
}
