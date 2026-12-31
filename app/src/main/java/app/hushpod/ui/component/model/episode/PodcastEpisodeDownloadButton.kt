package app.hushpod.ui.component.model.episode

import android.text.format.Formatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.api.db.model.PodcastEpisodeDownloadState
import app.hushpod.api.download.DownloadTracker
import app.hushpod.manager.DownloadManager
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIcons
import app.hushpod.ui.component.ui.UiLabeledAction
import app.hushpod.ui.dialog.bottomsheet.DownloadManagementBottomSheet
import app.hushpod.ui.helper.LocalDatabase
import kotlinx.coroutines.launch

/** Shows if the episode is downloaded. A tap downloads it, or opens the download sheet. */
@Composable
fun PodcastEpisodeDownloadButton(
    bundle: PodcastEpisodeBundle,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val db = LocalDatabase.current
    var showSheet by remember { mutableStateOf(false) }
    val download = bundle.download
    val openSheet = { showSheet = true }
    val startDownload: () -> Unit = {
        scope.launch { DownloadManager.downloadEpisode(context, db, bundle.episode.id) }
    }

    when (download?.parseState()) {
        null -> UiLabeledAction(
            icon = Icons.Rounded.Download,
            label = stringResource(R.string.common_action_download),
            tint = tint,
            modifier = modifier,
            onClick = startDownload
        )
        PodcastEpisodeDownloadState.NOT_DOWNLOADED -> UiLabeledAction(
            icon = Icons.Rounded.Schedule,
            label = stringResource(R.string.common_waiting),
            tint = tint,
            modifier = modifier,
            onClick = openSheet
        )
        PodcastEpisodeDownloadState.DOWNLOADING -> {
            val live by remember(bundle.episode.id) { DownloadTracker.observe(bundle.episode.id) }
                .collectAsStateWithLifecycle(initialValue = null)
            val fraction = live?.fraction
                ?: (download.progress.toFloat() / download.size.coerceAtLeast(1)).coerceIn(0f, 1f)
            UiLabeledAction(
                icon = Icons.Rounded.Download,
                label = stringResource(R.string.common_downloading),
                detail = "${(fraction * 100).toInt()}%",
                progress = fraction,
                tint = tint,
                modifier = modifier,
                onClick = openSheet
            )
        }
        PodcastEpisodeDownloadState.DOWNLOADED -> UiLabeledAction(
            icon = UiIcons.Downloaded,
            label = stringResource(R.string.common_downloaded),
            detail = remember(download.size) {
                download.size.takeIf { it > 0 }?.let { Formatter.formatShortFileSize(context, it) }
            },
            tint = UiColors.success,
            labelColor = UiColors.success,
            modifier = modifier,
            onClick = openSheet
        )
        PodcastEpisodeDownloadState.FAILED -> UiLabeledAction(
            icon = Icons.Rounded.ErrorOutline,
            label = stringResource(R.string.episode_download_failed),
            labelLines = 2,
            tint = MaterialTheme.colorScheme.error,
            modifier = modifier,
            onClick = startDownload
        )
    }

    if (showSheet) DownloadManagementBottomSheet(bundle = bundle, onDismiss = { showSheet = false })
}
