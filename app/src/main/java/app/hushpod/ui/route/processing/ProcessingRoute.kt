package app.hushpod.ui.route.processing

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeModel
import app.hushpod.ui.component.common.BackButton
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.model.episode.formatHoursMinutes
import app.hushpod.ui.component.ui.UiArtwork
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiEmptyState
import app.hushpod.ui.component.ui.UiEpisodeText
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiIconButtonVariant
import app.hushpod.ui.component.ui.UiListRow
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.component.ui.UiTopBar
import app.hushpod.ui.component.ui.uiProgressCard
import app.hushpod.ui.formatEpisodeDay
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.vm.ProcessingViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The analysis finds the words until this percentage, and the ads after it. */
private const val ADS_STAGE_START_PERCENT = 60

/** The Processing tab: the episodes in process, in line, failed, and processed (by podcast). */
@Composable
fun ProcessingRoute(
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit,
    onClickPodcast: (origin: String) -> Unit,
    /** Null when the screen is a tab. */
    onBack: (() -> Unit)?
) {
    val context = LocalContext.current
    val db = LocalDatabase.current
    val scope = rememberCoroutineScope()
    val vm = viewModel { ProcessingViewModel(context, db) }
    val sections by vm.sections.collectAsStateWithLifecycle()

    ProcessingScreen(
        sections = sections,
        listState = vm.lazyListState,
        onBack = onBack,
        onClickPodcast = onClickPodcast,
        onClickEpisode = { episodeId ->
            scope.launch {
                val bundle = withContext(Dispatchers.IO) { db.podcastEpisodes().getSyncNullable(episodeId) }
                if (bundle != null) onClickEpisode(bundle.episode)
            }
        },
        onCancel = vm::cancel,
        onRetry = vm::retry
    )
}

@Composable
internal fun ProcessingScreen(
    sections: ProcessingSections?,
    listState: LazyListState,
    onBack: (() -> Unit)?,
    onClickPodcast: (origin: String) -> Unit,
    onClickEpisode: (episodeId: String) -> Unit,
    onCancel: (episodeId: String) -> Unit,
    onRetry: (episodeId: String) -> Unit
) {
    var expandedPodcasts by rememberSaveable { mutableStateOf(emptyList<String>()) }

    Scaffold(
        topBar = {
            UiTopBar(
                title = stringResource(R.string.route_processing),
                navigationIcon = { if (onBack != null) BackButton(onClick = onBack) }
            )
        }
    ) { inset ->
        when {
            sections == null -> Unit
            sections.isEmpty -> UiEmptyState(
                modifier = Modifier.padding(inset),
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.processing_empty_title),
                text = stringResource(R.string.processing_empty_text)
            )
            else -> LazyColumn(
                modifier = Modifier
                    .padding(inset)
                    .fillMaxSize(),
                state = listState
            ) {
                // The list holds its position at the first visible key. This one is always there, so a
                // list at its top stays at the top when a new section comes in.
                item(key = "TOP") { Spacer(Modifier.height(1.dp)) }
                episodeSection("NOW", R.string.processing_section_now, sections.running) { item ->
                    RunningEpisodeCard(item, onClickEpisode, onCancel)
                }
                episodeSection("WAITING", R.string.processing_section_waiting, sections.waiting) { item ->
                    ProcessingEpisodeRow(item, onClickEpisode, onCancel, onRetry)
                }
                episodeSection("FAILED", R.string.processing_section_failed, sections.failed) { item ->
                    ProcessingEpisodeRow(item, onClickEpisode, onCancel, onRetry)
                }
                if (sections.processed.isNotEmpty()) {
                    item(key = "DONE", contentType = "header") {
                        SectionHeader(
                            stringResource(R.string.processing_section_done),
                            sections.processed.sumOf { it.episodes.size }
                        )
                    }
                }
                sections.processed.forEach { podcast ->
                    val expanded = podcast.origin in expandedPodcasts
                    item(key = "PODCAST:${podcast.origin}", contentType = "podcast") {
                        ProcessedPodcastRow(
                            podcast = podcast,
                            expanded = expanded,
                            onClickArtwork = { onClickPodcast(podcast.origin) },
                            onToggle = {
                                expandedPodcasts = if (expanded) expandedPodcasts - podcast.origin
                                else expandedPodcasts + podcast.origin
                            }
                        )
                    }
                    if (expanded) {
                        items(podcast.episodes, key = { "DONE:${it.episode.id}" }, contentType = { "done" }) { item ->
                            ProcessedEpisodeRow(item, onClick = { onClickEpisode(item.episode.id) })
                        }
                    }
                }
                item(key = "PLAYER_SPACER") { FloatingMediaPlayerSpacer() }
            }
        }
    }
}

private fun LazyListScope.episodeSection(
    key: String,
    title: Int,
    episodes: List<ProcessingItem>,
    row: @Composable (ProcessingItem) -> Unit
) {
    if (episodes.isEmpty()) return
    item(key = key, contentType = "header") { SectionHeader(stringResource(title), episodes.size) }
    items(episodes, key = { "EPISODE:${it.episode.id}" }, contentType = { "episode" }) { row(it) }
}

/** The same line as the total above the queue in Up Next. */
@Composable
private fun SectionHeader(title: String, count: Int) {
    Text(
        text = "$title · $count",
        style = UiText.rowSubtitle,
        color = UiColors.mutedForeground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = UiSpacing.screen, vertical = 14.dp)
            .semantics { heading() }
    )
}

/** The episode in the scan: the card fills up, as the current episode does in Up Next. */
@Composable
private fun RunningEpisodeCard(
    item: ProcessingItem,
    onClick: (episodeId: String) -> Unit,
    onCancel: (episodeId: String) -> Unit
) {
    val episode = item.episode
    val percent = (item.state as? ProcessingState.Running)?.percent ?: 0
    Row(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .fillMaxWidth()
            .uiProgressCard { percent / 100f }
            .clickable(role = Role.Button) { onClick(episode.id) }
            .heightIn(min = 72.dp)
            .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UiArtwork(model = episode.imageUrl, size = 56.dp)
        Spacer(Modifier.width(16.dp))
        UiEpisodeText(
            modifier = Modifier.weight(1f),
            overline = episode.podcastTitle,
            title = episode.title,
            details = stateText(item.state),
            // Lighter than in the rows: the card is lighter than the page.
            muted = UiColors.foreground.copy(alpha = 0.75f)
        )
        CancelButton(episode.title) { onCancel(episode.id) }
    }
}

/** An episode that waits or failed. */
@Composable
private fun ProcessingEpisodeRow(
    item: ProcessingItem,
    onClick: (episodeId: String) -> Unit,
    onCancel: (episodeId: String) -> Unit,
    onRetry: (episodeId: String) -> Unit
) {
    val episode = item.episode
    val failed = item.state is ProcessingState.Failed
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { onClick(episode.id) }
                .heightIn(min = 79.dp)
                .padding(start = UiSpacing.screen, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UiArtwork(model = episode.imageUrl, size = 56.dp)
            Spacer(Modifier.width(16.dp))
            UiEpisodeText(
                modifier = Modifier.weight(1f),
                overline = episode.podcastTitle,
                title = episode.title,
                details = stateText(item.state),
                detailsColor = if (failed) MaterialTheme.colorScheme.error else UiColors.mutedForeground,
                detailsMaxLines = 2
            )
            if (failed) {
                UiIconButton(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.processing_retry, episode.title),
                    onClick = { onRetry(episode.id) }
                )
            } else {
                CancelButton(episode.title) { onCancel(episode.id) }
            }
        }
        UiSeparator(Modifier.padding(horizontal = UiSpacing.screen))
    }
}

@Composable
private fun CancelButton(episodeTitle: String, onClick: () -> Unit) {
    UiIconButton(
        icon = Icons.Rounded.Close,
        contentDescription = stringResource(R.string.processing_cancel, episodeTitle),
        onClick = onClick,
        variant = UiIconButtonVariant.Muted
    )
}

/** A podcast with processed episodes, as a row of Playlists. */
@Composable
private fun ProcessedPodcastRow(
    podcast: ProcessedPodcast,
    expanded: Boolean,
    onClickArtwork: () -> Unit,
    onToggle: () -> Unit
) {
    Column {
        UiListRow(
            title = podcast.title,
            subtitle = when {
                podcast.adCount > 0 ->
                    pluralStringResource(R.plurals.processing_ads, podcast.adCount, podcast.adCount)
                podcast.anyAdsChecked -> stringResource(R.string.processing_no_ads)
                else -> stringResource(R.string.processing_words_only)
            },
            onClick = onToggle,
            leading = {
                UiArtwork(
                    model = podcast.imageUrl,
                    size = 56.dp,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onClickArtwork),
                    contentDescription = podcast.title
                )
            },
            trailing = {
                Text(podcast.episodes.size.toString(), style = UiText.rowTitle, color = UiColors.mutedForeground)
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.processing_hide_episodes else R.string.processing_show_episodes
                    ),
                    tint = UiColors.icon
                )
            }
        )
        UiSeparator(Modifier.padding(horizontal = UiSpacing.screen))
    }
}

/** A processed episode, as a row of the podcast page, on the same deeper page color. */
@Composable
private fun ProcessedEpisodeRow(item: ProcessingItem, onClick: () -> Unit) {
    val context = LocalContext.current
    val adsChecked = (item.state as? ProcessingState.Done)?.adsChecked == true
    Column(Modifier.background(UiColors.page)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 79.dp)
                .padding(horizontal = UiSpacing.screen, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UiEpisodeText(
                modifier = Modifier.weight(1f),
                overline = formatEpisodeDay(context, item.episode.pubDate),
                title = item.episode.title,
                details = resultText(item),
                detailsIcon = if (adsChecked) {
                    {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = UiColors.success,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else null
            )
        }
        UiSeparator(Modifier.padding(horizontal = UiSpacing.screen))
    }
}

@Composable
private fun stateText(state: ProcessingState): String = when (state) {
    is ProcessingState.Running -> stringResource(
        when {
            state.onWorker -> R.string.processing_stage_worker
            state.percent < ADS_STAGE_START_PERCENT -> R.string.processing_stage_words
            else -> R.string.processing_stage_ads
        },
        state.percent
    )
    is ProcessingState.Waiting -> stringResource(
        if (state.forCharger) R.string.processing_waits_for_charger else R.string.processing_in_line
    )
    is ProcessingState.Failed -> state.reason ?: stringResource(R.string.processing_stopped)
    is ProcessingState.Done -> ""
}

@Composable
private fun resultText(item: ProcessingItem): String = when {
    item.adCount > 0 -> pluralStringResource(R.plurals.processing_ads, item.adCount, item.adCount) +
        " · " + formatHoursMinutes((item.adTotalMs / 1000L).toInt())
    (item.state as? ProcessingState.Done)?.adsChecked == false -> stringResource(R.string.processing_words_only)
    else -> stringResource(R.string.processing_no_ads)
}
