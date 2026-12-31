package app.hushpod.ui.component.model.episode

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.vm.MediaPlayerViewModel

/** The round play button of the episode page. */
@Composable
fun PodcastEpisodePlayButton(
    bundle: PodcastEpisodeBundle,
    tint: Color,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vm = viewModel<MediaPlayerViewModel>()
    val isCurrent = vm.metadataEpisodeId == bundle.episode.id

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = tint,
        contentColor = UiColors.background,
        onClick = {
            when {
                isCurrent && vm.isPlaying -> vm.pause()
                isCurrent && vm.canResumeCurrentEpisode -> vm.play()
                else -> vm.play(context, bundle)
            }
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = isCurrent && vm.isPlaying,
                transitionSpec = app.hushpod.ui.theme.AppMotion.contentSwap()
            ) { playing ->
                Icon(
                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (playing) R.string.common_action_pause else R.string.common_action_play
                    ),
                    modifier = Modifier.size(size * 0.6f)
                )
            }
        }
    }
}
