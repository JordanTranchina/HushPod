package app.hushpod.ui.route.processing

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeModel
import app.hushpod.ui.component.common.BackButton
import app.hushpod.ui.component.layout.InfoLayout
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.ui.UiArtwork
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiIconButtonVariant
import app.hushpod.ui.component.ui.UiListRow
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.component.ui.UiTopBar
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
            sections.isEmpty -> InfoLayout(
                modifier = Modifier.padding(inset),
                icon = Icons.Rounded.GraphicEq,
                title = { stringResource(R.string.processing_empty_title) }
            ) {
                Text(stringResource(R.string.processing_empty_text), textAlign = TextAlign.Center)
            }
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
                    ProcessingEpisodeRow(item, onClickEpisode, onCancel, onRetry)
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
                            UiListRow(
                                title = item.episode.title,
                                subtitle = resultText(item),
                                titleStyle = UiText.rowSubtitle,
                                minHeight = 60.dp,
                                onClick = { onClickEpisode(item.episode.id) },
                                // In line with the podcast's name.
                                leading = { Spacer(Modifier.width(56.dp)) }
                            )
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

@Composable
private fun SectionHeader(title: String, count: Int) {
    Text(
        text = "$title · $count".uppercase(LocalLocale.current.platformLocale),
        style = UiText.overline,
        color = UiColors.mutedForeground,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = UiSpacing.screen, end = UiSpacing.screen, top = 24.dp, bottom = 8.dp)
            .semantics { heading() }
    )
}

/** An episode that isn't processed yet. */
@Composable
private fun ProcessingEpisodeRow(
    item: ProcessingItem,
    onClick: (episodeId: String) -> Unit,
    onCancel: (episodeId: String) -> Unit,
    onRetry: (episodeId: String) -> Unit
) {
    val state = item.state
    val episode = item.episode
    val failed = state is ProcessingState.Failed
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { onClick(episode.id) }
                .heightIn(min = 80.dp)
                .padding(start = UiSpacing.screen, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UiArtwork(model = episode.imageUrl, size = 56.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = episode.title,
                    style = UiText.rowTitle,
                    color = UiColors.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = episode.podcastTitle,
                    style = UiText.rowSubtitle,
                    color = UiColors.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state is ProcessingState.Running) {
                    LinearProgressIndicator(
                        progress = { state.percent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        color = UiColors.accent,
                        trackColor = UiColors.border
                    )
                }
                Text(
                    text = stateText(state),
                    style = UiText.rowSubtitle,
                    color = when (state) {
                        is ProcessingState.Failed -> MaterialTheme.colorScheme.error
                        is ProcessingState.Running -> UiColors.accent
                        else -> UiColors.mutedForeground
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            UiIconButton(
                icon = if (failed) Icons.Rounded.Refresh else Icons.Rounded.Close,
                contentDescription = stringResource(
                    if (failed) R.string.processing_retry else R.string.processing_cancel,
                    episode.title
                ),
                onClick = { if (failed) onRetry(episode.id) else onCancel(episode.id) },
                variant = if (failed) UiIconButtonVariant.Accent else UiIconButtonVariant.Muted
            )
        }
        UiSeparator()
    }
}

@Composable
private fun ProcessedPodcastRow(
    podcast: ProcessedPodcast,
    expanded: Boolean,
    onClickArtwork: () -> Unit,
    onToggle: () -> Unit
) {
    val episodeCount = pluralStringResource(R.plurals.episode_count, podcast.episodes.size, podcast.episodes.size)
    val result = when {
        podcast.adCount > 0 -> pluralStringResource(R.plurals.processing_ads, podcast.adCount, podcast.adCount)
        podcast.anyAdsChecked -> stringResource(R.string.processing_no_ads)
        else -> stringResource(R.string.processing_words_only)
    }
    Column {
        UiSeparator()
        UiListRow(
            title = podcast.title,
            subtitle = "$episodeCount · $result",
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
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.processing_hide_episodes else R.string.processing_show_episodes
                    ),
                    tint = UiColors.icon
                )
            }
        )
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
        " · " + DateUtils.formatElapsedTime(item.adTotalMs / 1000L)
    (item.state as? ProcessingState.Done)?.adsChecked == false -> stringResource(R.string.processing_words_only)
    else -> stringResource(R.string.processing_no_ads)
}
