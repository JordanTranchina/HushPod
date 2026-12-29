package app.hushpod.ui.dialog.bottomsheet.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.api.db.model.PodcastEpisodeDownloadState
import app.hushpod.ui.component.common.SheetOverscroll
import app.hushpod.ui.component.model.episode.formatHoursMinutes
import app.hushpod.ui.component.model.episode.formatPocketCastsDuration
import app.hushpod.ui.component.ui.UiArtwork
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiIcons
import app.hushpod.ui.component.ui.UiRadius
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.component.ui.UiTopBar
import app.hushpod.ui.formatEpisodeDay
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.helper.LocalSettingsRepository
import app.hushpod.ui.vm.MediaPlayerViewModel
import app.hushpod.utils.getEpisodeId
import app.hushpod.utils.getOrigin
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaPlayerQueueBottomSheet(
    onOpenEpisode: (
        origin: String,
        id: String
    ) -> Unit,
    /** What the now playing card does. The full player passes nothing to do: it is behind the sheet. */
    onOpenPlayer: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val vm = viewModel<MediaPlayerViewModel>()
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    fun hideThen(after: () -> Unit = {}) {
        scope.launch {
            sheetState.hide()
            onDismiss()
            after()
        }
    }

    ModalBottomSheet(
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
        containerColor = UiColors.background,
        dragHandle = null,
        onDismissRequest = onDismiss
    ) {
        // Stretch overscroll without the sheet's "stretch, pause, bounce" (see SheetOverscroll).
        SheetOverscroll {
            PlayerSheetBlur()
            Column(Modifier.fillMaxSize()) {
                UiTopBar(
                    title = stringResource(R.string.route_up_next),
                    navigationIcon = {
                        UiIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.common_action_close),
                            onClick = { hideThen() }
                        )
                    },
                    actions = { UpNextClearAction() }
                )
                UpNextQueueList(
                    modifier = Modifier.weight(1f),
                    onOpenEpisode = { origin, id -> hideThen { onOpenEpisode(origin, id) } },
                    onOpenPlayer = { hideThen { (onOpenPlayer ?: vm::openPlayer)() } },
                    onAfterPlayFromQueue = { hideThen() }
                )
            }
        }
    }
}

/** Removes every episode from Up Next, after a question. Hidden while the queue is empty. */
@Composable
internal fun UpNextClearAction() {
    val vm = viewModel<MediaPlayerViewModel>()
    var showClearDialog by remember { mutableStateOf(false) }

    if (vm.queueIndex.isNotEmpty()) {
        UiIconButton(
            icon = UiIcons.ClearUpNext,
            contentDescription = stringResource(R.string.up_next_clear),
            onClick = { showClearDialog = true }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Up Next?") },
            text = { Text("Remove all ${vm.queueIndex.size} queued episodes? The currently playing episode will keep playing.") },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    onClick = {
                        vm.clearQueue()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun UpNextQueueList(
    /** Leaves room for the mini player after the last row. */
    showMiniPlayerSpacer: Boolean = false,
    showNowPlayingCard: Boolean = true,
    onOpenEpisode: (origin: String, id: String) -> Unit,
    onOpenPlayer: () -> Unit = {},
    onAfterPlayFromQueue: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val settingsRepository = LocalSettingsRepository.current
    val vm = viewModel<MediaPlayerViewModel>()
    val tapUpNextToPlay = settingsRepository.behavior.tapUpNextToPlay.collectAsState(true)

    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }

    val hasNowPlayingCard = showNowPlayingCard && vm.mediaMetadata != null
    // The line with the number of episodes is always the last item before the queue.
    val headerCount = 1 + (if (hasNowPlayingCard) 1 else 0)

    val localQueue = remember { androidx.compose.runtime.mutableStateListOf<androidx.media3.common.MediaItem>() }
    var isDragging by remember { mutableStateOf(false) }
    var dragFromIdx by remember { androidx.compose.runtime.mutableIntStateOf(-1) }
    var dragToIdx by remember { androidx.compose.runtime.mutableIntStateOf(-1) }

    LaunchedEffect(vm.queueItems.toList(), isDragging) {
        if (!isDragging) {
            localQueue.clear()
            localQueue.addAll(vm.queueItems)
        }
    }

    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(
        lazyListState = lazyListState
    ) { from, to ->
        if (from.index >= headerCount && to.index >= headerCount) {
            val fromQ = from.index - headerCount
            val toQ = to.index - headerCount
            if (fromQ in localQueue.indices && toQ in localQueue.indices && fromQ != toQ) {
                if (dragFromIdx == -1) dragFromIdx = fromQ
                dragToIdx = toQ
                localQueue.add(toQ, localQueue.removeAt(fromQ))
                // M10: a tick each time the dragged episode passes another.
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentFrequentTick)
            }
        }
    }

    val db = LocalDatabase.current
    val queuedIds = vm.queue.toList()
    // SQLite takes a limited number of ids at a time; later rows still show their title and artwork.
    val bundles by remember(db, queuedIds) {
        db.podcastEpisodes().observeByIds(queuedIds.take(900))
            .map { rows -> rows.associateBy { it.episode.id } }
    }.collectAsStateWithLifecycle(initialValue = emptyMap())

    Box(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize()
        ) {
            if (hasNowPlayingCard) {
                item(key = "NOW_PLAYING") {
                    NowPlayingCard(vm = vm, onClick = onOpenPlayer)
                }
            }

            item(key = "HEADER") {
                val secondsLeft = localQueue.sumOf { item ->
                    bundles[item.getEpisodeId().orEmpty()]?.secondsLeft() ?: 0
                }
                val episodes = pluralStringResource(R.plurals.episode_count, localQueue.size, localQueue.size)
                if (localQueue.isNotEmpty()) Text(
                    text = if (secondsLeft > 0) {
                        stringResource(R.string.up_next_time_left, episodes, formatHoursMinutes(secondsLeft))
                    } else episodes,
                    style = UiText.rowSubtitle,
                    color = UiColors.mutedForeground,
                    modifier = Modifier.padding(horizontal = UiSpacing.screen, vertical = 14.dp)
                )
            }

            if (localQueue.isEmpty()) {
                item(key = "EMPTY") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = UiIcons.UpNext,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = UiColors.icon
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Nothing up next",
                            style = UiText.menu,
                            color = UiColors.foreground
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add episodes from any podcast or listing to build your queue.",
                            style = UiText.rowSubtitle,
                            color = UiColors.mutedForeground,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(
                    count = localQueue.size,
                    key = { idx ->
                        localQueue[idx].getEpisodeId().orEmpty().ifBlank { idx.toString() }
                    }
                ) { queueIndexIndex ->
                    val mediaItem = localQueue[queueIndexIndex]
                    val itemKey = mediaItem.getEpisodeId().orEmpty().ifBlank { queueIndexIndex.toString() }

                    ReorderableItem(
                        state = reorderableLazyListState,
                        key = itemKey
                    ) {
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value != SwipeToDismissBoxValue.Settled) {
                                    val removedEpisodeId = mediaItem.getEpisodeId().orEmpty()
                                    val removedQueuePos = localQueue.indexOfFirst {
                                        it.getEpisodeId() == removedEpisodeId
                                    }.takeIf { it >= 0 } ?: queueIndexIndex
                                    if (removedQueuePos in localQueue.indices) {
                                        localQueue.removeAt(removedQueuePos)
                                    }
                                    if (removedEpisodeId.isNotEmpty()) {
                                        vm.dequeue(removedEpisodeId)
                                    }
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Removed from Up Next",
                                            actionLabel = "Undo",
                                            duration = androidx.compose.material3.SnackbarDuration.Short
                                        )
                                        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                            vm.insertInQueue(removedQueuePos, mediaItem)
                                        }
                                    }
                                    true
                                } else {
                                    false
                                }
                            }
                        )

                        LaunchedEffect(itemKey) {
                            if (dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
                                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                            }
                        }

                        LaunchedEffect(dismissState.targetValue) {
                            if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate)
                            }
                        }

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                val direction = dismissState.dismissDirection
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = if (direction == SwipeToDismissBoxValue.StartToEnd) {
                                        Alignment.CenterStart
                                    } else {
                                        Alignment.CenterEnd
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Remove from queue",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        ) {
                            UpNextRow(
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                                        placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                                        fadeOutSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
                                    )
                                    .longPressDraggableHandle(
                                        onDragStarted = {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate)
                                            isDragging = true
                                            dragFromIdx = -1
                                            dragToIdx = -1
                                        },
                                        onDragStopped = {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureEnd)
                                            if (dragFromIdx >= 0 && dragToIdx >= 0 && dragFromIdx != dragToIdx) {
                                                vm.moveQueueItem(dragFromIdx, dragToIdx)
                                            }
                                            isDragging = false
                                            dragFromIdx = -1
                                            dragToIdx = -1
                                        }
                                    ),
                                dragModifier = Modifier.draggableHandle(
                                    onDragStarted = {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate)
                                        isDragging = true
                                        dragFromIdx = -1
                                        dragToIdx = -1
                                    },
                                    onDragStopped = {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureEnd)
                                        if (dragFromIdx >= 0 && dragToIdx >= 0 && dragFromIdx != dragToIdx) {
                                            vm.moveQueueItem(dragFromIdx, dragToIdx)
                                        }
                                        isDragging = false
                                        dragFromIdx = -1
                                        dragToIdx = -1
                                    }
                                ),
                                mediaItem = mediaItem,
                                bundle = bundles[mediaItem.getEpisodeId().orEmpty()],
                                onOpenDetails = {
                                    onOpenEpisode(
                                        mediaItem.getOrigin().orEmpty(),
                                        mediaItem.getEpisodeId().orEmpty()
                                    )
                                },
                                onClick = {
                                    if (tapUpNextToPlay.value) {
                                        vm.playFromQueue(queueIndexIndex)
                                        onAfterPlayFromQueue()
                                    } else {
                                        onOpenEpisode(
                                            mediaItem.getOrigin().orEmpty(),
                                            mediaItem.getEpisodeId().orEmpty()
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
            if (showMiniPlayerSpacer) {
                item(key = "MINI_PLAYER_SPACER") {
                    app.hushpod.ui.component.media.FloatingMediaPlayerSpacer()
                }
            }
        }
        androidx.compose.material3.SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = if (showMiniPlayerSpacer) {
                        app.hushpod.ui.component.media.LocalFloatingMediaPlayerHeight.current
                    } else {
                        0.dp
                    }
                )
        )
    }
}

private fun PodcastEpisodeBundle.secondsLeft(): Int {
    if (episode.duration <= 0) return 0
    return (episode.duration - (playState?.state ?: 0)).coerceAtLeast(0)
}

/** The current episode at the top of Up Next. The lighter part of the card is what's already played. */
@Composable
private fun NowPlayingCard(vm: MediaPlayerViewModel, onClick: () -> Unit) {
    val position = vm.rememberLivePositionMsState(1000L)
    val duration = vm.currentDuration
    val played = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    val rest = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val db = LocalDatabase.current
    val episodeId = vm.metadataEpisodeId
    val bundle by remember(db, episodeId) {
        db.podcastEpisodes().observeByIds(listOfNotNull(episodeId)).map { it.firstOrNull() }
    }.collectAsStateWithLifecycle(initialValue = null)

    Row(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(UiRadius.control)
            .drawBehind {
                drawRect(rest)
                val fraction = if (duration > 1L) (position.value.toFloat() / duration).coerceIn(0f, 1f) else 0f
                val width = size.width * fraction
                val left = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - width else 0f
                drawRect(
                    played,
                    topLeft = androidx.compose.ui.geometry.Offset(left, 0f),
                    size = androidx.compose.ui.geometry.Size(width, size.height)
                )
            }
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.up_next_open_player),
                onClick = onClick
            )
            .heightIn(min = 72.dp)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UiArtwork(model = vm.mediaMetadata?.artworkUri, size = 56.dp)
        Spacer(Modifier.width(16.dp))
        val minutesLeft by remember(position, duration) {
            derivedStateOf { ((duration - position.value) / 60_000L).toInt().coerceAtLeast(0) }
        }
        UpNextText(
            modifier = Modifier.weight(1f),
            pubDate = bundle?.episode?.pubDate,
            title = vm.mediaMetadata?.title?.toString().orEmpty(),
            details = if (duration > 1L) "${formatHoursMinutes(minutesLeft * 60)} left" else "",
            // Lighter than in the rows: the card is lighter than the page.
            muted = UiColors.foreground.copy(alpha = 0.75f),
            // While the episode loads, the podcast's name fills the date line.
            fallbackOverline = (vm.mediaMetadata?.artist ?: vm.mediaMetadata?.subtitle)?.toString(),
            downloaded = bundle?.download?.state == PodcastEpisodeDownloadState.DOWNLOADED.value
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.KeyboardArrowUp,
                contentDescription = null,
                tint = UiColors.foreground,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
    }
}

@Composable
private fun UpNextRow(
    mediaItem: androidx.media3.common.MediaItem,
    bundle: PodcastEpisodeBundle?,
    onOpenDetails: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dragModifier: Modifier = Modifier
) {
    Column(modifier.background(UiColors.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 79.dp)
                .padding(start = UiSpacing.screen, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UiArtwork(
                model = bundle?.episode?.imageUrl ?: mediaItem.mediaMetadata.artworkUri,
                size = 56.dp,
                contentDescription = stringResource(R.string.up_next_episode_details),
                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenDetails)
            )
            Spacer(Modifier.width(16.dp))
            UpNextText(
                modifier = Modifier.weight(1f),
                pubDate = bundle?.episode?.pubDate,
                title = bundle?.episode?.title ?: mediaItem.mediaMetadata.title?.toString().orEmpty(),
                details = bundle?.let {
                    formatPocketCastsDuration(
                        durationSec = it.episode.duration,
                        progressSec = it.playState?.state ?: 0,
                        isPlayed = it.playState?.played == true
                    )
                }.orEmpty(),
                fallbackOverline = mediaItem.mediaMetadata.artist?.toString(),
                downloaded = bundle?.download?.state == PodcastEpisodeDownloadState.DOWNLOADED.value
            )
            Box(
                modifier = dragModifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    UiIcons.DragHandle,
                    contentDescription = stringResource(R.string.up_next_reorder),
                    tint = UiColors.icon,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        UiSeparator(Modifier.padding(horizontal = UiSpacing.screen))
    }
}

/** Date, title and time left: the three lines of a row in Up Next. */
@Composable
private fun UpNextText(
    pubDate: Long?,
    title: String,
    details: String,
    fallbackOverline: String?,
    downloaded: Boolean,
    modifier: Modifier = Modifier,
    muted: Color = UiColors.mutedForeground
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val locale = androidx.compose.ui.platform.LocalLocale.current.platformLocale
    val overline = remember(pubDate, fallbackOverline, locale) {
        (pubDate?.let { formatEpisodeDay(context, it) } ?: fallbackOverline.orEmpty()).uppercase(locale)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = overline,
            style = UiText.overline,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = title,
            style = UiText.rowTitle,
            color = UiColors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (downloaded) Icon(
                UiIcons.Downloaded,
                contentDescription = "Downloaded",
                tint = UiColors.success,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = details,
                style = UiText.rowSubtitle.copy(fontSize = 14.sp, lineHeight = 18.sp),
                color = muted,
                maxLines = 1
            )
        }
    }
}
