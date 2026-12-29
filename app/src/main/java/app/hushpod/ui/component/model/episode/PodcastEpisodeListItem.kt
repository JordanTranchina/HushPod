package app.hushpod.ui.component.model.episode

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.api.db.model.PodcastEpisodeDownloadState
import app.hushpod.api.download.DownloadTracker
import app.hushpod.automute.dsp.ReadinessBadge
import app.hushpod.automute.storage.AutoMuteDatabase
import app.hushpod.manager.DownloadManager
import app.hushpod.ui.component.ui.UiArtwork
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIcons
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.formatEpisodeDay
import app.hushpod.ui.theme.Typography
import app.hushpod.ui.theme.expressiveMenuShape
import app.hushpod.ui.vm.MediaPlayerViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun PodcastEpisodeListItem(
    modifier: Modifier = Modifier,
    bundle: PodcastEpisodeBundle,
    overlineText: String = LocalContext.current.let { ctx ->
        remember(bundle.episode.pubDate) {
            formatEpisodeDay(ctx, bundle.episode.pubDate)
        }
    },
    titleText: String = bundle.episode.title,
    descriptionText: String = bundle.episode.description,
    leadingContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable () -> Unit = { },
    index: Int = 0,
    count: Int = 0,
    isSelected: Boolean = false,
    showArtwork: Boolean = true,
    /** S7: from the list's one Set of queued ids.  Null looks it up here. */
    inQueue: Boolean? = null,
    /** S7: pass the list's player view model so each row doesn't look it up. */
    playerVm: MediaPlayerViewModel? = null,
    onLongClick: (() -> Unit)? = null,
    /** Must match the page, because a swipe shows its actions behind the row. */
    colors: ListItemColors = ListItemDefaults.colors(containerColor = UiColors.background),
    /** Space at the sides, for lists that go from edge to edge. */
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
    /** Color of the play button. The podcast page passes the show's own color. */
    tint: Color = UiColors.accent,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val db = app.hushpod.ui.helper.LocalDatabase.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val playerVm = playerVm ?: viewModel<MediaPlayerViewModel>()
    val autoMuteDb = remember(context) { AutoMuteDatabase.getInstance(context) }
    val analysisStatus by remember(bundle.episode.id, autoMuteDb) {
        autoMuteDb.statusMapFlow
            .map { it[bundle.episode.id] }
            .distinctUntilChanged()
    }.collectAsState(initial = null)
    val downloadProgress by remember(bundle.episode.id) {
        DownloadTracker.progress
            .map { it[bundle.episode.id] }
            .distinctUntilChanged()
    }.collectAsState(initial = null)
    val readinessBadge = remember(analysisStatus?.badge) {
        runCatching {
            analysisStatus?.badge?.let { ReadinessBadge.valueOf(it) }
        }.getOrNull() ?: ReadinessBadge.NOT_PROCESSED
    }

    val isPlayed = bundle.playState?.played == true
    val durationSec = bundle.episode.duration
    val progressSec = bundle.playState?.state ?: 0
    val hasProgress = !isPlayed && durationSec > 0 && progressSec > 0
    val progressFraction = if (hasProgress) {
        (progressSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val formattedDuration = remember(durationSec, progressSec, isPlayed) {
        formatPocketCastsDuration(
            durationSec = durationSec,
            progressSec = progressSec,
            isPlayed = isPlayed
        )
    }

    // Item 2: a download waiting in the "Download removed · Undo" window already looks removed.
    val removalPending = bundle.episode.id in app.hushpod.ui.component.common.swipeable.PendingDownloadDeletes.hiddenIds
    val isDownloaded = !removalPending && bundle.download?.state == PodcastEpisodeDownloadState.DOWNLOADED.value
    val isDownloading = !removalPending && bundle.download?.state == PodcastEpisodeDownloadState.DOWNLOADING.value
    val isFailed = !removalPending && bundle.download?.state == PodcastEpisodeDownloadState.FAILED.value
    val isProcessed = readinessBadge == ReadinessBadge.READY || readinessBadge == ReadinessBadge.WORD_MUTE_READY
    val isAnalyzing = readinessBadge == ReadinessBadge.ANALYZING
    val isInQueue = inQueue ?: playerVm.queue.contains(bundle.episode.id)
    // S7: derived per row, so play/pause elsewhere only recomposes the row it concerns.
    val isCurrentlyEpisode by remember(playerVm, bundle.episode.id) {
        androidx.compose.runtime.derivedStateOf { playerVm.metadataEpisodeId == bundle.episode.id }
    }
    val isActivelyPlaying by remember(playerVm, bundle.episode.id) {
        androidx.compose.runtime.derivedStateOf {
            playerVm.metadataEpisodeId == bundle.episode.id && playerVm.isPlaying
        }
    }

    val shape = episodeRowShape(index = index, count = count)

    // D1: one spoken summary of the row's state, e.g. "Played, downloaded, HushPod ready".
    val stateSummary = episodeRowStateDescription(
        isPlayed = isPlayed,
        hasProgress = hasProgress,
        isInQueue = isInQueue,
        isDownloaded = isDownloaded,
        isDownloading = isDownloading,
        downloadFailed = isFailed,
        isProcessed = isProcessed,
        isAnalyzing = isAnalyzing,
        isPlayingNow = isActivelyPlaying
    )
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        colors.containerColor
    }

    var showContextMenu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    val clickModifier = if (onLongClick != null) {
        Modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Select episode") {
                        onLongClick()
                        true
                    },
                    CustomAccessibilityAction("Play next") {
                        playerVm.playNext(context, bundle)
                        true
                    },
                    CustomAccessibilityAction("Play last") {
                        playerVm.enqueue(context, bundle)
                        true
                    }
                )
            }
    } else {
        Modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showContextMenu = true }
            )
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Play next") {
                        playerVm.playNext(context, bundle)
                        true
                    },
                    CustomAccessibilityAction("Play last") {
                        playerVm.enqueue(context, bundle)
                        true
                    }
                )
            }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        androidx.compose.material3.DropdownMenu(
            shape = expressiveMenuShape,
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false }
        ) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Play next") },
                onClick = {
                    showContextMenu = false
                    playerVm.playNext(context, bundle)
                }
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("Play last") },
                onClick = {
                    showContextMenu = false
                    playerVm.enqueue(context, bundle)
                }
            )
            if (!isDownloaded && !isDownloading) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Download") },
                    onClick = {
                        showContextMenu = false
                        scope.launch {
                            DownloadManager.downloadEpisode(context, db, bundle.episode.id)
                        }
                    }
                )
            }
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(if (isPlayed) "Mark as unplayed" else "Mark as played") },
                onClick = {
                    showContextMenu = false
                    scope.launch {
                        db.podcastEpisodePlayStates().savePlayed(bundle.episode.id, !isPlayed)
                        if (!isPlayed) {
                            playerVm.removeEpisodeFromPlaybackAndQueue(bundle.episode.id)
                        }
                    }
                }
            )
        }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickModifier)
            .semantics {
                stateDescription = stateSummary
                if (onLongClick != null) selected = isSelected
            },
        shape = shape,
        color = containerColor
    ) {
        Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 80.dp)
                .padding(start = horizontalPadding, end = (horizontalPadding - 8.dp).coerceAtLeast(0.dp))
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else if (leadingContent != null) {
                leadingContent()
            } else if (showArtwork) {
                UiArtwork(
                    model = bundle.episode.imageUrl,
                    size = 56.dp,
                    contentDescription = stringResource(R.string.common_cover_image)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(if (isPlayed) 0.6f else 1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val locale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
                    val epTypeLabel = when (bundle.episode.episodeType) {
                        "trailer" -> stringResource(R.string.episode_type_trailer).uppercase(locale)
                        "bonus" -> stringResource(R.string.episode_type_bonus).uppercase(locale)
                        else -> null
                    }
                    if (epTypeLabel != null) {
                        Text(
                            text = epTypeLabel,
                            style = Typography.labelSmallEmphasized,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    val episodeNumberLabel = bundle.episode.episodeNumber?.takeIf { it > 0 }?.let {
                        stringResource(R.string.episode_number_short, it)
                    }
                    val formattedOverline = buildString {
                        episodeNumberLabel?.let { append(it).append(" · ") }
                        append(overlineText)
                    }

                    Text(
                        text = formattedOverline.uppercase(locale),
                        style = UiText.overline,
                        color = UiColors.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (bundle.episode.explicit) {
                        app.hushpod.ui.component.model.podcast.ExplicitBadge()
                    }
                }

                Text(
                    text = titleText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = UiText.episodeTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isInQueue) {
                        Icon(
                            imageVector = UiIcons.UpNext,
                            contentDescription = "In Up Next",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    when {
                        isDownloading -> {
                            val pct = downloadProgress?.percent
                            val label = downloadProgress?.sourceLabel.orEmpty()
                            val statusText = when {
                                label.isNotBlank() && (downloadProgress?.totalBytes ?: -1L) <= 0L -> label
                                pct != null && pct >= 0 -> "Downloading $pct%"
                                else -> "Downloading…"
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        isAnalyzing -> {
                            val pct = analysisStatus?.progressPercent ?: 0
                            Text(
                                text = "Processing $pct%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        isFailed -> {
                            Surface(
                                onClick = {
                                    scope.launch {
                                        DownloadManager.downloadEpisode(context, db, bundle.episode.id)
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.common_action_retry),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                        else -> {
                            if (isDownloaded) {
                                Icon(
                                    imageVector = UiIcons.Downloaded,
                                    contentDescription = "Downloaded",
                                    tint = UiColors.success,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (isProcessed) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = "HushPod ready",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (formattedDuration.isNotEmpty()) {
                        Text(
                            text = formattedDuration,
                            style = UiText.rowSubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    if (isPlayed) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Played",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    trailingContent()
                }

                supportingContent?.invoke()
            }

            EpisodePlayButton(
                isPlaying = isActivelyPlaying,
                isPlayed = isPlayed,
                progress = progressFraction,
                tint = tint,
                onClick = {
                    if (!isCurrentlyEpisode) {
                        playerVm.play(context, bundle)
                    } else if (playerVm.isPlaying) {
                        playerVm.pause()
                    } else if (playerVm.canResumeCurrentEpisode) {
                        playerVm.play()
                    } else {
                        playerVm.play(context, bundle)
                    }
                }
            )
        }
        UiSeparator(Modifier.padding(start = horizontalPadding))
        }
    }
    }
}

/** Play, pause or replay in a ring. The ring shows how much of the episode is played. */
@Composable
private fun EpisodePlayButton(
    isPlaying: Boolean,
    isPlayed: Boolean,
    progress: Float,
    tint: Color,
    onClick: () -> Unit
) {
    androidx.compose.material3.IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                // The ring is what's left to play, as in Pocket Casts: full for a new episode.
                progress = { if (isPlayed) 0f else 1f - progress },
                modifier = Modifier
                    .size(32.dp)
                    .graphicsLayer { scaleX = -1f },
                strokeWidth = 2.dp,
                color = tint,
                trackColor = tint.copy(alpha = 0.35f),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Butt,
                gapSize = 0.dp
            )
            Icon(
                imageVector = when {
                    isPlaying -> Icons.Rounded.Pause
                    isPlayed -> Icons.Rounded.Replay
                    else -> Icons.Rounded.PlayArrow
                },
                contentDescription = when {
                    isPlaying -> "Pause"
                    isPlayed -> "Replay"
                    else -> "Play"
                },
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * The row's outline. M11: swipe rows pass the same shape to
 * [app.hushpod.ui.component.common.swipeable.SwipeableItem], so the actions behind the row match it.
 * Rows are flat, with a line between them, so the position doesn't change the shape.
 */
@Suppress("UNUSED_PARAMETER")
fun episodeRowShape(index: Int, count: Int): androidx.compose.ui.graphics.Shape =
    androidx.compose.ui.graphics.RectangleShape

/** D1: what TalkBack says about an episode row's state, most important first. */
fun episodeRowStateDescription(
    isPlayed: Boolean,
    hasProgress: Boolean,
    isInQueue: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    downloadFailed: Boolean,
    isProcessed: Boolean,
    isAnalyzing: Boolean,
    isPlayingNow: Boolean
): String {
    val parts = ArrayList<String>(5)
    when {
        isPlayingNow -> parts += "Playing"
        isPlayed -> parts += "Played"
        hasProgress -> parts += "In progress"
        else -> parts += "Unplayed"
    }
    if (isInQueue) parts += "in Up Next"
    when {
        isDownloading -> parts += "downloading"
        downloadFailed -> parts += "download failed"
        isDownloaded -> parts += "downloaded"
    }
    when {
        isAnalyzing -> parts += "HushPod processing"
        isProcessed -> parts += "HushPod ready"
    }
    return parts.joinToString(", ")
}

internal fun formatPocketCastsDuration(
    durationSec: Int,
    progressSec: Int,
    isPlayed: Boolean
): String {
    if (durationSec <= 0) return ""
    val remainingSec = if (!isPlayed && progressSec > 0) {
        (durationSec - progressSec).coerceAtLeast(60)
    } else {
        durationSec
    }
    val base = formatHoursMinutes(remainingSec)
    return if (!isPlayed && progressSec > 0) "$base left" else base
}

/** For example "1h 4m", "2h" or "40m". At least one minute. */
internal fun formatHoursMinutes(seconds: Int): String {
    val totalMin = (seconds / 60).coerceAtLeast(1)
    val hours = totalMin / 60
    val mins = totalMin % 60
    return when {
        hours > 0 && mins > 0 -> "${hours}h ${mins}m"
        hours > 0 -> "${hours}h"
        else -> "${mins}m"
    }
}
