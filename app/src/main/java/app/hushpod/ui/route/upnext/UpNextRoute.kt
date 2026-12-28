package app.hushpod.ui.route.upnext

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeModel
import app.hushpod.ui.dialog.bottomsheet.media.UpNextQueueList
import app.hushpod.ui.helper.LocalDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Up Next tab: the same queue as the player's Up Next sheet, as a full screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpNextRoute(
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit
) {
    val scope = rememberCoroutineScope()
    val db = LocalDatabase.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.route_up_next),
                        modifier = Modifier.semantics { heading() }
                    )
                }
            )
        }
    ) { inset ->
        UpNextQueueList(
            modifier = Modifier
                .padding(inset)
                .fillMaxSize(),
            showHeaderTitle = false,
            showMiniPlayerSpacer = true,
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
