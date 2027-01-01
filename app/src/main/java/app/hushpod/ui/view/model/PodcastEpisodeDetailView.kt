package app.hushpod.ui.view.model

import app.hushpod.Features
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.hushpod.automute.storage.toDomain
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.api.db.model.PodcastModel
import app.hushpod.ui.component.DetailsList
import app.hushpod.ui.component.DetailsListItemModel
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiRadius
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.formatEpisodePlayTime
import app.hushpod.ui.theme.Typography

/** The page of one episode, in the layout of Pocket Casts. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastEpisodeDetailView(
    bundle: PodcastEpisodeBundle,
    parent: PodcastModel?,
    /** The color of the artwork, for the play button and the icons. Null for the app's own color. */
    tintSeed: Int?,
    showBackButton: Boolean = true,
    onShowParent: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val episode = bundle.episode
    val tint = rememberEpisodePageTint(tintSeed)

    val detailPlayerVm = androidx.lifecycle.viewmodel.compose.viewModel<app.hushpod.ui.dialog.bottomsheet.media.PlayerScreenViewModel>(
        key = "episode_detail_shared"
    )
    val detailMediaVm = androidx.lifecycle.viewmodel.compose.viewModel<app.hushpod.ui.vm.MediaPlayerViewModel>()
    LaunchedEffect(episode.id, episode.duration) {
        detailPlayerVm.bindEpisode(episode.id, episode.duration * 1000L)
    }
    val chaptersScoped by detailPlayerVm.resolvedChaptersScoped.collectAsState()
    val transcriptScoped by detailPlayerVm.transcriptStateScoped.collectAsState()
    val mutesScoped by detailPlayerVm.muteSegmentsScoped.collectAsState()
    val adsScoped by detailPlayerVm.adSegmentsScoped.collectAsState()
    val detailChapters = chaptersScoped.valueFor(episode.id) ?: emptyList()
    val detailTranscriptState = transcriptScoped.valueFor(episode.id)
        ?: app.hushpod.ui.dialog.bottomsheet.media.TranscriptLoadState.Loading
    val detailMutes = mutesScoped.valueFor(episode.id) ?: emptyList()
    val detailAds = adsScoped.valueFor(episode.id) ?: emptyList()
    val devMode by app.hushpod.ui.helper.LocalSettingsRepository.current
        .hushCast.devMode.collectAsState(initial = false)
    var pendingWordMute by remember { mutableStateOf<app.hushpod.automute.engine.Word?>(null) }
    var showNeedsDownloadDialog by remember { mutableStateOf(false) }
    val pageScope = rememberCoroutineScope()
    val pageDb = app.hushpod.ui.helper.LocalDatabase.current

    val processEpisode: () -> Unit = {
        pageScope.launch {
            // I13: one entry, routed like every other "Process" button.
            val outcome = app.hushpod.ui.hushcast.HushCastAnalyze.start(
                context = context,
                db = pageDb,
                episodeId = episode.id,
                actionMode = app.hushpod.background.HushCastEngineBridge.defaultActionMode
            )
            if (outcome == app.hushpod.ui.hushcast.HushCastAnalyze.Outcome.NEEDS_DOWNLOAD) {
                showNeedsDownloadDialog = true
            } else {
                android.widget.Toast.makeText(
                    context,
                    app.hushpod.ui.hushcast.HushCastAnalyze.message(outcome),
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    if (showNeedsDownloadDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNeedsDownloadDialog = false },
            title = { Text("Download and process this episode?") },
            text = { Text("HushPod needs the episode on your phone to transcribe it and find ads.") },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        showNeedsDownloadDialog = false
                        pageScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            val method = if (app.hushpod.automute.engine.HushCastPrefs.isWorkerActive(context)) {
                                app.hushpod.automute.engine.DownloadAnalysisMethod.AUTO
                            } else {
                                app.hushpod.automute.engine.DownloadAnalysisMethod.ON_DEVICE
                            }
                            app.hushpod.manager.DownloadManager.downloadEpisode(
                                context = context,
                                db = pageDb,
                                episodeId = episode.id,
                                downloadMethod = method
                            )
                        }
                    }
                ) {
                    Text("Download & process")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showNeedsDownloadDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // T1 & C6: Transcript & Chapters on Episode Detail page (shown after the show notes)
    var showDetailTranscriptSheet by remember { mutableStateOf(false) }

    if (showDetailTranscriptSheet) {
        androidx.compose.material3.ModalBottomSheet(
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
            sheetMaxWidth = androidx.compose.ui.unit.Dp.Infinity,
            onDismissRequest = { showDetailTranscriptSheet = false }
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(640.dp)) {
                val isCurrentEpisode = detailMediaVm.metadataEpisodeId == episode.id
                val livePos = detailMediaVm.rememberLivePositionMsState(100L)
                val notPlayingPos = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
                val detailAdWindows = remember(detailAds) { detailAds.map { it.toDomain() } }
                val autoSkipStarts = remember(detailAdWindows, isCurrentEpisode) {
                    if (!isCurrentEpisode) emptySet()
                    else app.hushpod.background.HushCastEngineBridge.adSkipObserver
                        .getActiveAutoSkipRanges().map { it.startMs }.toSet()
                }
                app.hushpod.ui.dialog.bottomsheet.media.TranscriptOverlay(
                    state = detailTranscriptState,
                    episodeTitle = episode.title,
                    positionMsState = if (isCurrentEpisode) livePos else notPlayingPos,
                    isPlaying = isCurrentEpisode && detailMediaVm.isPlaying,
                    muteWindows = remember(detailMutes) { detailMutes.map { it.toDomain() } },
                    adWindows = detailAdWindows,
                    autoSkipAdStarts = autoSkipStarts,
                    // T3: only for the episode that's playing (the skip state lives in the player).
                    onPlayAnyway = if (isCurrentEpisode) {
                        { ad ->
                            app.hushpod.background.HushCastEngineBridge.adSkipObserver.bypassAd(ad.startMs)
                            detailMediaVm.seek(ad.startMs)
                            if (!detailMediaVm.isPlaying) detailMediaVm.play()
                        }
                    } else null,
                    onClose = { showDetailTranscriptSheet = false },
                    onSeekToMs = { posMs ->
                        if (detailMediaVm.metadataEpisodeId != episode.id) {
                            detailMediaVm.play(context, bundle, startPositionMs = posMs)
                        } else {
                            detailMediaVm.seek(posMs)
                        }
                    },
                    // Item 5: same as the player: unmute turns this spot's segment(s) off,
                    // mute adds the word to the list.
                    onMuteWord = { word -> pendingWordMute = word },
                    onShareTxt = { lines ->
                        detailPlayerVm.shareTranscriptTxt(context, episode.title, lines)
                    },
                    onRetry = { detailPlayerVm.retryPublisherTranscript() },
                    onProcessNow = null,
                    onDownloadNow = null,
                    bottomControlsPadding = 24.dp
                )
            }
        }
    }

    pendingWordMute?.let { word ->
        app.hushpod.ui.dialog.bottomsheet.media.WordMuteDialog(
            word = word,
            muteSegments = detailMutes,
            onUnmuteSegments = { ids -> detailPlayerVm.setMuteSegmentsEnabled(ids, false) },
            onAddMuteWord = { clean ->
                detailPlayerVm.addMuteWordRule(clean, app.hushpod.background.HushCastEngineBridge.defaultActionMode)
            },
            onDismiss = { pendingWordMute = null }
        )
    }

    Scaffold(
        topBar = {
            EpisodeTopBar(
                episode = episode,
                tint = tint,
                showBackButton = showBackButton,
                onBack = onBack
            ) {
                EpisodeMoreMenu(
                    bundle = bundle,
                    tint = tint,
                    devMode = devMode,
                    hasChapters = detailChapters.isNotEmpty(),
                    onProcess = processEpisode
                )
            }
        },
        containerColor = UiColors.background
    ) { insets ->
        Column(
            Modifier
                .padding(insets)
                .verticalScroll(rememberScrollState())
        ) {
            EpisodeHeader(
                episode = episode,
                parent = parent,
                tint = tint,
                onShowParent = onShowParent
            )
            EpisodeActionRow(bundle = bundle, tint = tint, onProcess = processEpisode)

            Column(Modifier.padding(horizontal = UiSpacing.screen)) {
                EpisodeDateLine(bundle)

                if (detailTranscriptState is app.hushpod.ui.dialog.bottomsheet.media.TranscriptLoadState.Ready) {
                    EpisodeTranscriptCard(tint = tint, onClick = { showDetailTranscriptSheet = true })
                    Spacer(Modifier.height(12.dp))
                }

                EpisodeShowNotes(episode)

                val soundbites = remember(episode.soundbitesJson) {
                    app.hushpod.api.rss.PodcastMetadataJson.decodeSoundbites(episode.soundbitesJson)
                }
                val episodePersons = remember(episode.personsJson) {
                    app.hushpod.api.rss.PodcastMetadataJson.decodePersons(episode.personsJson)
                }

                Spacer(Modifier.height(16.dp))
                if (Features.PREVIEWS && soundbites.isNotEmpty()) {
                    app.hushpod.ui.component.model.podcast.EpisodeSoundbitesRow(
                        episode = episode,
                        soundbites = soundbites
                    )
                    Spacer(Modifier.height(12.dp))
                }

                if (episodePersons.isNotEmpty()) {
                    app.hushpod.ui.component.model.podcast.PodcastPersonsRow(
                        persons = episodePersons,
                        onClickUrl = { uriHandler.openUri(it) }
                    )
                    Spacer(Modifier.height(12.dp))
                }

                if (detailChapters.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    var showAllChapters by androidx.compose.runtime.saveable.rememberSaveable(episode.id) {
                        mutableStateOf(false)
                    }
                    val collapsible = detailChapters.size > 4
                    val shownChapters = if (collapsible && !showAllChapters) detailChapters.take(3) else detailChapters
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = UiRadius.control,
                        color = UiColors.page,
                        contentColor = UiColors.foreground
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = "Chapters (${detailChapters.size})",
                                style = UiText.label,
                                color = tint
                            )
                            Spacer(Modifier.height(8.dp))
                            shownChapters.forEach { ch ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            detailMediaVm.play(context, bundle, startPositionMs = ch.startMs)
                                        }
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ch.title,
                                        style = UiText.rowSubtitle,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = android.text.format.DateUtils.formatElapsedTime(ch.startMs / 1000L),
                                        style = Typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (collapsible) {
                                androidx.compose.material3.TextButton(
                                    onClick = { showAllChapters = !showAllChapters }
                                ) {
                                    Text(
                                        if (showAllChapters) {
                                            stringResource(R.string.episode_chapters_show_fewer)
                                        } else {
                                            stringResource(R.string.episode_chapters_show_all, detailChapters.size)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                DetailsList(
                    items = listOfNotNull(
                        DetailsListItemModel(
                            icon = Icons.Rounded.Person,
                            label = R.string.common_author,
                            value = episode.author
                        ),
                        DetailsListItemModel(
                            icon = Icons.Rounded.AccessTime,
                            label = R.string.common_duration,
                            value = formatEpisodePlayTime(
                                context = LocalContext.current,
                                duration = episode.duration
                            )
                        ),
                        if (episode.commentsUrl.isNotBlank()) DetailsListItemModel(
                            icon = Icons.Rounded.Link,
                            label = R.string.common_comments,
                            value = episode.commentsUrl,
                            onClick = {
                                uriHandler.openUri(episode.commentsUrl)
                            }
                        ) else null,
                        DetailsListItemModel(
                            icon = Icons.Rounded.Link,
                            label = R.string.common_source,
                            value = episode.link,
                            onClick = {
                                uriHandler.openUri(episode.link)
                            }
                        ),
                        DetailsListItemModel(
                            icon = Icons.Rounded.RssFeed,
                            label = R.string.common_rss_feed,
                            value = episode.origin
                        ),
                        // I13: the audio URL and GUID are for debugging; developer mode only.
                        if (devMode) DetailsListItemModel(
                            icon = Icons.Rounded.AudioFile,
                            label = R.string.common_audio_file,
                            value = episode.audioUrl,
                            onClick = {
                                uriHandler.openUri(episode.audioUrl)
                            }
                        ) else null,
                        if (devMode) DetailsListItemModel(
                            icon = Icons.AutoMirrored.Rounded.Label,
                            label = R.string.common_guid,
                            value = episode.guid
                        ) else null
                    )
                )
            }

            FloatingMediaPlayerSpacer()
            Spacer(Modifier.height(24.dp))
        }
    }
}
