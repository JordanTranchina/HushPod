package app.hushpod.ui.component.model.episode

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.ui.component.ui.UiLabeledAction
import app.hushpod.ui.helper.LocalDatabase
import kotlinx.coroutines.launch

@Composable
fun PodcastEpisodeMarkAsPlayedButton(
    bundle: PodcastEpisodeBundle,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val db = LocalDatabase.current
    val mediaPlayerVm: app.hushpod.ui.vm.MediaPlayerViewModel =
        androidx.lifecycle.viewmodel.compose.viewModel()

    val playState = bundle.playState

    val played = playState?.played == true

    UiLabeledAction(
        icon = if (played) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
        label = stringResource(if (played) R.string.episode_mark_unplayed else R.string.episode_mark_played),
        labelLines = 2,
        tint = tint,
        modifier = modifier,
        onClick = onClick@{
            if(playState == null) return@onClick

            scope.launch {
                if(!playState.played) {
                    db.podcastEpisodes()
                        .unnewAndUpdateNewEpisodesCount(
                            origin = bundle.episode.origin,
                            episodeId = bundle.episode.id
                        )
                }

                if(playState.played) {
                    db.podcastEpisodePlayStates().set(
                        bundle.episode.id, 0, false
                    )

                    db.syncActions()
                        .addPlayState(
                            origin = bundle.episode.origin,
                            episodeId = bundle.episode.id,
                            audioUrl = bundle.episode.audioUrl,
                            duration = bundle.episode.duration,
                            state = 0,
                            played = false
                        )
                } else {
                    db.podcastEpisodePlayStates()
                        .savePlayed(bundle.episode.id, true)

                    db.syncActions()
                        .addPlayState(
                            origin = bundle.episode.origin,
                            episodeId = bundle.episode.id,
                            audioUrl = bundle.episode.audioUrl,
                            duration = bundle.episode.duration,
                            state = bundle.episode.duration,
                            played = true
                        )

                    mediaPlayerVm.removeEpisodeFromPlaybackAndQueue(bundle.episode.id)
                }
            }
        }
    )
}
