package app.hushpod.ui.component.model.episode

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIcons
import app.hushpod.ui.component.ui.UiLabeledAction
import app.hushpod.ui.dialog.bottomsheet.DownloadManagementBottomSheet
import app.hushpod.ui.route.processing.EpisodeScan
import app.hushpod.ui.route.processing.ProcessingState
import app.hushpod.ui.route.processing.adsText
import app.hushpod.ui.route.processing.observeEpisodeScan
import app.hushpod.ui.route.processing.stateText

/** Shows if the episode is processed. A tap processes it, or opens the sheet with the scan result. */
@Composable
fun PodcastEpisodeProcessButton(
    bundle: PodcastEpisodeBundle,
    tint: Color,
    onProcess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scan by remember(context, bundle.episode.id) { observeEpisodeScan(context, bundle.episode.id) }
        .collectAsStateWithLifecycle(null)
    var showSheet by remember { mutableStateOf(false) }

    EpisodeProcessAction(
        scan = scan,
        tint = tint,
        modifier = modifier,
        onProcess = onProcess,
        onShowResult = { text ->
            // The sheet is about the download, so without a download there is only the text.
            if (bundle.download != null) showSheet = true
            else Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    )

    if (showSheet) DownloadManagementBottomSheet(bundle = bundle, onDismiss = { showSheet = false })
}

@Composable
internal fun EpisodeProcessAction(
    /** Null while it loads. */
    scan: EpisodeScan?,
    tint: Color,
    onProcess: () -> Unit,
    onShowResult: (text: String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (val state = scan?.state) {
        null -> UiLabeledAction(
            icon = Icons.Rounded.GraphicEq,
            label = if (scan == null) "…" else stringResource(R.string.episode_process),
            tint = tint,
            enabled = scan != null,
            modifier = modifier,
            onClick = onProcess
        )
        is ProcessingState.Running -> {
            val text = stateText(state)
            UiLabeledAction(
                icon = Icons.Rounded.GraphicEq,
                label = stringResource(R.string.route_processing),
                detail = "${state.percent}%",
                progress = state.percent / 100f,
                tint = tint,
                modifier = modifier,
                onClick = { onShowResult(text) }
            )
        }
        is ProcessingState.Waiting -> {
            val text = stateText(state)
            UiLabeledAction(
                icon = Icons.Rounded.Schedule,
                label = stringResource(R.string.episode_process_waiting),
                labelLines = 2,
                tint = tint,
                modifier = modifier,
                onClick = { onShowResult(text) }
            )
        }
        is ProcessingState.Failed -> UiLabeledAction(
            icon = Icons.Rounded.ErrorOutline,
            label = stringResource(R.string.processing_section_failed),
            labelLines = 2,
            tint = MaterialTheme.colorScheme.error,
            modifier = modifier,
            onClick = onProcess
        )
        is ProcessingState.Done -> if (state.adsChecked) {
            val count = scan.ads?.adCount ?: 0
            val text = adsText(count, scan.ads?.totalMs ?: 0L)
            UiLabeledAction(
                icon = UiIcons.Processed,
                label = stringResource(R.string.processing_scan_done),
                detail = if (count == 0) stringResource(R.string.processing_no_ads)
                else pluralStringResource(R.plurals.processing_ads, count, count),
                tint = UiColors.success,
                labelColor = UiColors.success,
                modifier = modifier,
                onClick = { onShowResult(text) }
            )
        } else UiLabeledAction(
            icon = Icons.Rounded.GraphicEq,
            label = stringResource(R.string.episode_process),
            detail = stringResource(R.string.episode_words_only),
            tint = tint,
            modifier = modifier,
            onClick = onProcess
        )
    }
}
