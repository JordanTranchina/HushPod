package app.hushpod.ui.view.model

import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import app.hushpod.AppActivity
import app.hushpod.R
import app.hushpod.api.db.dao.PodcastEpisodesFilter
import app.hushpod.api.db.dao.PodcastEpisodesOrder
import app.hushpod.api.db.dao.PodcastEpisodesOrderBy
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.api.db.model.PodcastEpisodeModel
import app.hushpod.api.db.model.PodcastModel
import app.hushpod.ui.component.DetailsList
import app.hushpod.ui.component.DetailsListItemModel
import app.hushpod.ui.component.PodiumSnackbarHost
import app.hushpod.ui.component.common.swipeable.SwipeableItem
import app.hushpod.ui.component.layout.InfoLayout
import app.hushpod.ui.component.media.FloatingMediaPlayerBreakpoint
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.media.LocalFloatingMediaPlayerHeight
import app.hushpod.ui.component.model.episode.PodcastEpisodeListItem
import app.hushpod.ui.component.model.podcast.PodcastEpisodeSearchRow
import app.hushpod.ui.component.autodownload.PodcastAutoDownloadRow
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiIconButtonVariant
import app.hushpod.ui.component.ui.UiMenuItem
import app.hushpod.ui.component.ui.UiMenuSheet
import app.hushpod.ui.component.ui.UiRadius
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiTabs
import app.hushpod.ui.component.ui.rememberArtworkTint
import app.hushpod.ui.dialog.DeleteConfirmationDialog
import app.hushpod.ui.dialog.ShimmerAsyncImage
import app.hushpod.ui.dialog.bottomsheet.PodcastSettingsBottomSheet
import app.hushpod.ui.dialog.bottomsheet.podcast.PodcastFilterBottomSheet
import app.hushpod.ui.dialog.bottomsheet.podcast.PodcastOrderBottomSheet
import app.hushpod.ui.formatFileSize
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.vm.MediaPlayerViewModel
import app.hushpod.ui.vm.PodcastDetailViewModel
import coil3.compose.AsyncImagePainter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class Destinations(
    val index: Int,
    @StringRes val label: Int,
    val icon: ImageVector
) {
    EPISODES(0, R.string.common_episodes, Icons.AutoMirrored.Rounded.List),
    INFO(1, R.string.common_info, Icons.Default.Info)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PodcastDetailView(
    podcast: PodcastModel,
    showBackButton: Boolean = true,
    onBack: () -> Unit,
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit
) {
    val scope = rememberCoroutineScope()

    val db = LocalDatabase.current
    val activity = LocalActivity.current as AppActivity
    val settingsRepositoryForVm = app.hushpod.ui.helper.LocalSettingsRepository.current

    val vm = viewModel(key = podcast.origin) {
        PodcastDetailViewModel(db, podcast, settingsRepositoryForVm)
    }
    val subscriptionsVm = viewModel<app.hushpod.ui.vm.home.SubscriptionsViewModel>(
        viewModelStoreOwner = activity,
        key = "HOME_SUBSCRIPTIONS"
    ) {
        // Same arguments as Home: whichever screen creates this shared view model first, Home's
        // grid settings must be there (a deep link can open this page first).
        app.hushpod.ui.vm.home.SubscriptionsViewModel(db, settingsRepositoryForVm)
    }
    val cachedSubscriptions by subscriptionsVm.subscriptionsState.collectAsState()
    val cachedSubModel = remember(cachedSubscriptions, podcast.origin) {
        cachedSubscriptions?.firstOrNull { it.podcast.origin == podcast.origin }?.subscription
    }
    val playerVm = viewModel<MediaPlayerViewModel>()
    val context = androidx.compose.ui.platform.LocalContext.current
    val settingsRepository = app.hushpod.ui.helper.LocalSettingsRepository.current
    val itemSwipeRightAction by settingsRepository.behavior.episodeSwipeRightAction.collectAsStateWithLifecycle(
        app.hushpod.EpisodeSwipeAction.PLAY_NEXT
    )
    val secondaryRightType by settingsRepository.behavior.episodeSwipeRightSecondaryAction.collectAsStateWithLifecycle(
        app.hushpod.EpisodeSwipeAction.PLAY_LAST
    )
    val itemSwipeLeftAction by settingsRepository.behavior.episodeSwipeLeftAction.collectAsStateWithLifecycle(
        app.hushpod.EpisodeSwipeAction.MARK_PLAYED
    )
    val secondaryLeftType by settingsRepository.behavior.episodeSwipeLeftSecondaryAction.collectAsStateWithLifecycle(
        app.hushpod.EpisodeSwipeAction.DOWNLOAD
    )
    val queueEpisodeIds by remember(playerVm) {
        derivedStateOf { playerVm.queue.toHashSet() }
    }

    val subscription = vm.subscription.collectAsStateWithLifecycle(initialValue = cachedSubModel)
    val hasSeasons by vm.hasSeasons.collectAsStateWithLifecycle(initialValue = false)
    val episodePager = vm.episodePager.collectAsLazyPagingItems()
    val selectedEpisodeIds = remember(podcast.origin) { androidx.compose.runtime.mutableStateListOf<String>() }
    val inSelectionMode = selectedEpisodeIds.isNotEmpty()
    // B6: Back leaves multi-select before it leaves the page.
    androidx.activity.compose.BackHandler(enabled = inSelectionMode) {
        selectedEpisodeIds.clear()
    }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // M10: a haptic tick when a long-press starts multi-select.
    val toggleSelection: (String) -> Unit = { id ->
        if (id in selectedEpisodeIds) {
            selectedEpisodeIds.remove(id)
        } else {
            if (selectedEpisodeIds.isEmpty()) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            }
            selectedEpisodeIds.add(id)
        }
    }

    val isSubscribed = subscription.value != null
    var showOverflowMenu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var showMarkAllPlayedDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(vm.refreshError) {
        val err = vm.refreshError ?: return@LaunchedEffect
        vm.snackbarHostState.showSnackbar(err)
        vm.refreshError = null
    }

    if (showMarkAllPlayedDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showMarkAllPlayedDialog = false },
            title = { Text("Mark all as played?") },
            text = { Text("All episodes of ${podcast.fetchTitle()} will be marked as played.") },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        showMarkAllPlayedDialog = false
                        scope.launch {
                            db.podcastEpisodePlayStates().markAllPlayedForOrigin(podcast.origin)
                            vm.snackbarHostState.showSnackbar("Marked all episodes as played")
                        }
                    }
                ) {
                    Text("Mark as played")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { showMarkAllPlayedDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    var showMoveToFolder by remember { mutableStateOf(false) }
    var showSaveToList by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var downloadAllIds by remember { mutableStateOf<List<String>?>(null) }
    val folders by app.hushpod.PodcastGridOrganization.state.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            app.hushpod.PodcastGridOrganization.init(activity)
        }
    }

    if (showOverflowMenu) {
        val bar = vm.searchFilterOrderBarState
        val nothingToDownload = stringResource(R.string.podcast_download_all_none)
        val filters = bar.filter.size + bar.negativeFilter.size
        UiMenuSheet(
            onDismiss = { showOverflowMenu = false },
            items = buildList {
                add(UiMenuItem(Icons.Rounded.Refresh, stringResource(R.string.podcast_menu_refresh)) {
                    vm.updatePodcast(activity, podcast)
                })
                add(UiMenuItem(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    label = stringResource(R.string.podcast_menu_sort),
                    value = stringResource(
                        when (bar.orderBy.value) {
                            PodcastEpisodesOrderBy.TITLE -> R.string.orderby_title
                            PodcastEpisodesOrderBy.DURATION -> R.string.orderby_duration
                            PodcastEpisodesOrderBy.DATE ->
                                if (bar.order.value == PodcastEpisodesOrder.DESCENDING) R.string.podcast_sort_newest
                                else R.string.podcast_sort_oldest
                        }
                    )
                ) { showSortSheet = true })
                if (hasSeasons) add(UiMenuItem(
                    icon = Icons.Rounded.ViewAgenda,
                    label = stringResource(R.string.podcast_menu_group),
                    value = stringResource(
                        if (bar.groupBySeason.value) R.string.podcast_menu_group_season
                        else R.string.podcast_menu_group_none
                    ),
                    closesSheet = false
                ) { bar.setGroupBySeason(!bar.groupBySeason.value) })
                add(UiMenuItem(
                    icon = Icons.Rounded.FilterList,
                    label = stringResource(R.string.podcast_menu_filter),
                    value = if (filters > 0) filters.toString() else null
                ) { showFilterSheet = true })
                add(UiMenuItem(Icons.Rounded.FileDownload, stringResource(R.string.podcast_menu_download_all)) {
                    scope.launch {
                        val ids = vm.downloadableEpisodeIds()
                        if (ids.isEmpty()) vm.snackbarHostState.showSnackbar(nothingToDownload)
                        else downloadAllIds = ids
                    }
                })
                add(UiMenuItem(Icons.Rounded.Done, stringResource(R.string.podcast_menu_mark_all_played)) {
                    showMarkAllPlayedDialog = true
                })
                add(UiMenuItem(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.podcast_menu_add_to_playlist)) {
                    showSaveToList = true
                })
                add(UiMenuItem(
                    icon = Icons.Rounded.Delete,
                    label = stringResource(R.string.podcast_menu_delete),
                    destructive = true
                ) { vm.showDeleteDialog.value = true })
            }
        )
    }

    if (showMoveToFolder) app.hushpod.ui.route.home.MoveToFolderDialog(
        podcastOrigin = podcast.origin,
        podcastTitle = podcast.fetchTitle(),
        folders = folders.folders,
        onDismiss = { showMoveToFolder = false }
    )
    if (showSaveToList) app.hushpod.ui.dialog.bottomsheet.SaveToListBottomSheet(
        contentId = podcast.origin,
        isPodcast = true
    ) { showSaveToList = false }
    if (showSortSheet) PodcastOrderBottomSheet(
        state = vm.searchFilterOrderBarState,
        onDismiss = { showSortSheet = false }
    )
    if (showFilterSheet) PodcastFilterBottomSheet(
        state = vm.searchFilterOrderBarState,
        onDismiss = { showFilterSheet = false }
    )
    downloadAllIds?.let { ids ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { downloadAllIds = null },
            title = { Text(stringResource(R.string.podcast_menu_download_all)) },
            text = { Text(stringResource(R.string.podcast_download_all_text, ids.size)) },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        downloadAllIds = null
                        // The activity's scope: starting many downloads must not stop with this page.
                        // Not on the main thread: a show can have hundreds of episodes.
                        activity.lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            ids.forEach {
                                app.hushpod.manager.DownloadManager.downloadEpisode(activity, db, it)
                            }
                        }
                    }
                ) { Text(stringResource(R.string.common_action_download)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { downloadAllIds = null }) {
                    Text(stringResource(R.string.common_action_cancel))
                }
            }
        )
    }

    val BACKDROP_SIZE = 124.dp
    val episodeTint = rememberArtworkTint(podcast.imageSeedColor)

    val isAtTop by remember {
        derivedStateOf { vm.lazyListState.firstVisibleItemIndex == 0 }
    }

    val isCollapsed by remember {
        derivedStateOf { vm.lazyListState.firstVisibleItemIndex > 0 }
    }

    val selectionFadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    // M7: the bar's colour animates as the header collapses, instead of snapping.
    val collapsedBarColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (isCollapsed) UiColors.background else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "podcastHeaderBar"
    )

    val showScrollUpButton by remember {
        derivedStateOf { vm.lazyListState.firstVisibleItemIndex > 7 && vm.selectedDestination == Destinations.EPISODES }
    }

    val pullState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = vm.isRefreshing,
        state = pullState,
        onRefresh = { vm.updatePodcast(activity, podcast) },
        indicator = {
            androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.LoadingIndicator(
                state = pullState,
                isRefreshing = vm.isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        BoxWithConstraints {
            Scaffold(
                snackbarHost = {
                    PodiumSnackbarHost(vm.snackbarHostState)
                },
                topBar = {
                    // M7: the selection bar cross-fades in and out instead of swapping instantly.
                    AnimatedContent(
                        targetState = inSelectionMode,
                        transitionSpec = {
                            fadeIn(selectionFadeSpec) togetherWith fadeOut(selectionFadeSpec)
                        },
                        label = "selectionTopBar"
                    ) { selecting ->
                    if(selecting) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                navigationIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                actionIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            navigationIcon = {
                                IconButton(onClick = { selectedEpisodeIds.clear() }) {
                                    Icon(Icons.Rounded.Close, "Clear selection")
                                }
                            },
                            title = {
                                Text("${selectedEpisodeIds.size} selected")
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        val allIds = (0 until episodePager.itemCount)
                                            .mapNotNull { episodePager.peek(it)?.episode?.id }
                                        if(selectedEpisodeIds.size == allIds.size) {
                                            selectedEpisodeIds.clear()
                                        } else {
                                            selectedEpisodeIds.clear()
                                            selectedEpisodeIds.addAll(allIds)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.SelectAll, "Select all")
                                }
                            }
                        )
                    } else {
                        TopAppBar(
                            navigationIcon = {
                                if (showBackButton) {
                                    UiIconButton(
                                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(R.string.common_action_back),
                                        onClick = onBack,
                                        variant = UiIconButtonVariant.Overlay
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = collapsedBarColor,
                                scrolledContainerColor = collapsedBarColor
                            ),
                            title = {
                                // M7: the title fades in as the header scrolls away.
                                AnimatedVisibility(
                                    visible = isCollapsed,
                                    enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                                ) {
                                    Text(
                                        text = podcast.fetchTitle(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            actions = {
                                val shareLabel = stringResource(R.string.common_action_share)
                                UiIconButton(
                                    icon = Icons.Rounded.Share,
                                    contentDescription = shareLabel,
                                    onClick = {
                                        val link = podcast.link.ifBlank { podcast.fetchFeedUrl() }
                                        val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                                            .setType("text/plain")
                                            .putExtra(android.content.Intent.EXTRA_TEXT, "${podcast.fetchTitle()}\n$link")
                                        context.startActivity(android.content.Intent.createChooser(send, shareLabel))
                                    },
                                    variant = UiIconButtonVariant.Overlay
                                )
                            }
                        )
                    }
                    }
                },
                bottomBar = {
                    // M7: the multi-select action bar slides up instead of popping in.
                    AnimatedVisibility(
                        visible = inSelectionMode,
                        enter = slideInVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } +
                            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                        exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } +
                            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 3.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 8.dp,
                                        end = 8.dp,
                                        top = 8.dp,
                                        bottom = 8.dp + if (maxWidth <= FloatingMediaPlayerBreakpoint) {
                                            LocalFloatingMediaPlayerHeight.current
                                        } else {
                                            0.dp
                                        }
                                    ),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val selectedBundles = (0 until episodePager.itemCount)
                                    .mapNotNull { episodePager.peek(it) }
                                    .filter { it.episode.id in selectedEpisodeIds }

                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        selectedBundles.asReversed().forEach { playerVm.playNext(context, it) }
                                        selectedEpisodeIds.clear()
                                    }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.QueuePlayNext, contentDescription = null)
                                        Text("Play next", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        selectedBundles.forEach { playerVm.enqueue(context, it) }
                                        selectedEpisodeIds.clear()
                                    }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                                        Text("Play last", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                val actionScope = rememberCoroutineScope()
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        val toDownload = selectedBundles.toList()
                                        selectedEpisodeIds.clear()
                                        actionScope.launch {
                                            toDownload.forEach {
                                                app.hushpod.manager.DownloadManager.downloadEpisode(context, db, it.episode.id)
                                            }
                                        }
                                    }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.FileDownload, contentDescription = null)
                                        Text("Download", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        val ids = selectedEpisodeIds.toList()
                                        scope.launch {
                                            ids.forEach { id ->
                                                db.podcastEpisodePlayStates().savePlayed(id, true)
                                                playerVm.removeEpisodeFromPlaybackAndQueue(id)
                                            }
                                        }
                                        selectedEpisodeIds.clear()
                                    }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.Done, contentDescription = null)
                                        Text("Mark as played", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = showScrollUpButton,
                        enter = app.hushpod.ui.theme.AppMotion.popIn(),
                        exit = app.hushpod.ui.theme.AppMotion.popOut()
                    ) {
                        FloatingActionButton(
                            modifier = Modifier.padding(
                                bottom = if(maxWidth <= FloatingMediaPlayerBreakpoint)
                                    LocalFloatingMediaPlayerHeight.current
                                else
                                    0.dp
                            ),
                            onClick = {
                                scope.launch {
                                    vm.lazyListState.animateScrollToItem(0)
                                }
                            }
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardArrowUp,
                                stringResource(R.string.common_action_scroll_to_top)
                            )
                        }
                    }
                },
                containerColor = UiColors.page
            ) { inset ->
                Box {
                    if(isAtTop) {
                        val backdropHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                            (inset.calculateTopPadding() + BACKDROP_SIZE).toPx()
                        }
                        ShimmerAsyncImage(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(inset.calculateTopPadding() + BACKDROP_SIZE)
                                // M7: fades out with the scroll (read while drawing, so no
                                // recomposition), so it doesn't pop when the header leaves.
                                .graphicsLayer {
                                    val offset = if (vm.lazyListState.firstVisibleItemIndex == 0) {
                                        vm.lazyListState.firstVisibleItemScrollOffset.toFloat()
                                    } else backdropHeightPx
                                    alpha = (1f - offset / backdropHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                }
                                .blur(40.dp, BlurredEdgeTreatment.Rectangle),

                            model = podcast.imageUrl,
                            contentDescription = null,

                            contentScale = ContentScale.Crop,
                            // The blur hides the detail, so a small image is enough.
                            targetSizePx = 192
                        )
                    }

                    LazyColumn(
                        state = if(episodePager.itemCount != 0)
                            vm.lazyListState
                        else
                            rememberLazyListState(),
                        contentPadding = PaddingValues(
                            bottom = inset.calculateBottomPadding()
                        )
                    ) {
                        item(
                            key = "BACKDROP"
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(inset.calculateTopPadding() + BACKDROP_SIZE)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                UiColors.page
                                            )
                                        )
                                    )
                            ) {
                                ShimmerAsyncImage(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 8.dp)
                                        .size(108.dp)
                                        .shadow(
                                            elevation = 8.dp,
                                            shape = UiRadius.control,
                                            clip = true
                                        ),

                                    model = podcast.imageUrl,
                                    contentDescription = null,

                                    onState = {
                                        // attempt to recalculate image seed color when = 0
                                        if(podcast.imageSeedColor != 0) return@ShimmerAsyncImage

                                        if(it is AsyncImagePainter.State.Success) {
                                            vm.updateImageSeedColor(activity, it.result.image)
                                        }
                                    },

                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        item(key = "HEADING") {
                            PodcastTitleBlock(podcast)
                        }

                        item(key = "BUTTON_ROW") {
                            PodcastActionRow(
                                podcast = podcast,
                                subscription = subscription.value,
                                onSubscribe = { vm.subscribe() },
                                onUnsubscribe = { vm.showUnsubscribeDialog.value = true },
                                onMoveToFolder = { showMoveToFolder = true },
                                onToggleNotifications = { enable ->
                                    if (enable) vm.enableNotifications() else vm.disableNotifications()
                                },
                                onOpenSettings = { vm.showSettingsBottomSheet.value = true }
                            )
                        }

                        subscription.value?.let {
                            item(key = "AUTO_DOWNLOAD") {
                                PodcastAutoDownloadRow(
                                    subscription = it,
                                    modifier = Modifier.background(UiColors.page)
                                )
                            }
                        }

                        item(key = "TAB_ROW") {
                            UiTabs(
                                modifier = Modifier
                                    .background(UiColors.page)
                                    .padding(vertical = 4.dp),
                                labels = Destinations.entries.map { stringResource(it.label) },
                                selectedIndex = vm.selectedDestination.index,
                                onSelect = { vm.selectedDestination = Destinations.entries[it] }
                            )
                        }

                        if(vm.selectedDestination == Destinations.INFO) {
                            podcastDetailViewInfoDestination(
                                podcast = podcast
                            )
                        } else if(vm.selectedDestination == Destinations.EPISODES) {
                            podcastDetailViewEpisodesDestination(
                                vm = vm,
                                scope = scope,
                                hasSeasons = hasSeasons,
                                episodePager = episodePager,
                                selectedEpisodeIds = selectedEpisodeIds,
                                playerVm = playerVm,
                                queueEpisodeIds = queueEpisodeIds,
                                tint = episodeTint,
                                itemSwipeRightAction = itemSwipeRightAction,
                                secondaryRightType = secondaryRightType,
                                itemSwipeLeftAction = itemSwipeLeftAction,
                                secondaryLeftType = secondaryLeftType,
                                onOpenOptions = { showOverflowMenu = true },
                                onToggleSelection = toggleSelection,
                                onClickEpisode = onClickEpisode
                            )
                        }

                        item {
                            FloatingMediaPlayerSpacer()
                        }
                    }
                }
            }
        }
    }

    if(vm.showSettingsBottomSheet.value) PodcastSettingsBottomSheet(
        onDismiss = {
            vm.showSettingsBottomSheet.value = false
        },
        podcast = podcast
    )

    if(vm.showDeleteDialog.value) DeleteConfirmationDialog(
        onDismiss = {
            vm.showDeleteDialog.value = false
        },
        title = "Delete podcast?",
        itemName = podcast.fetchTitle(),
        additionalText = stringResource(R.string.dialog_delete_confirmation_podcast),
        onConfirm = {
            vm.deletePodcast()
            onBack()
        }
    )

    if(vm.showUnsubscribeDialog.value) androidx.compose.material3.AlertDialog(
        onDismissRequest = {
            vm.showUnsubscribeDialog.value = false
        },
        title = {
            Text(stringResource(R.string.common_action_unsubscribe))
        },
        text = {
            Text("Unsubscribe from ${podcast.fetchTitle()}? Downloaded episodes and history will be kept.")
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = {
                    vm.showUnsubscribeDialog.value = false
                    vm.unsubscribe()
                }
            ) {
                Text(stringResource(R.string.common_action_unsubscribe))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = {
                    vm.showUnsubscribeDialog.value = false
                }
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun LazyListScope.podcastDetailViewEpisodesDestination(
    vm: PodcastDetailViewModel,
    scope: CoroutineScope,
    hasSeasons: Boolean,
    episodePager: LazyPagingItems<PodcastEpisodeBundle>,
    selectedEpisodeIds: MutableList<String>,
    playerVm: MediaPlayerViewModel,
    queueEpisodeIds: Set<String>,
    /** The show's own color, for the play buttons and links. */
    tint: Color,
    itemSwipeRightAction: app.hushpod.EpisodeSwipeAction,
    secondaryRightType: app.hushpod.EpisodeSwipeAction,
    itemSwipeLeftAction: app.hushpod.EpisodeSwipeAction,
    secondaryLeftType: app.hushpod.EpisodeSwipeAction,
    onOpenOptions: () -> Unit,
    onToggleSelection: (episodeId: String) -> Unit = { id ->
        if (id in selectedEpisodeIds) selectedEpisodeIds.remove(id) else selectedEpisodeIds.add(id)
    },
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit
) {
    item(key = "BAR") {
        val episodeCount by remember(vm) { vm.db.podcastEpisodes().observeCount(vm.podcast.origin) }
            .collectAsStateWithLifecycle(initialValue = null)
        val state = vm.searchFilterOrderBarState
        val playedHidden = PodcastEpisodesFilter.PLAYED in state.negativeFilter

        Column(
            modifier = Modifier
                .background(UiColors.page)
                .fillMaxWidth()
        ) {
            PodcastEpisodeSearchRow(
                modifier = Modifier.padding(vertical = 4.dp),
                state = state,
                onOpenOptions = onOpenOptions
            )
            Spacer(Modifier.height(8.dp))
            PodcastEpisodeInfoBar(
                episodeCount = episodeCount,
                playedHidden = playedHidden,
                tint = tint,
                onTogglePlayed = {
                    if (playedHidden) {
                        state.negativeFilter.remove(PodcastEpisodesFilter.PLAYED)
                    } else {
                        state.filter.remove(PodcastEpisodesFilter.PLAYED)
                        state.negativeFilter.add(PodcastEpisodesFilter.PLAYED)
                    }
                }
            )
        }
    }

    item {
        val isSearchFilterOrderBarStateDefault by vm.searchFilterOrderBarState.isDefault()

        if(episodePager.itemCount == 0 && episodePager.loadState.isIdle) InfoLayout(
            modifier = Modifier
                .heightIn(min = 200.dp)
                .animateItem(
    fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    fadeOutSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
),
            icon = when(isSearchFilterOrderBarStateDefault) {
                true -> Icons.Rounded.Inbox
                false -> Icons.Rounded.SearchOff
            },
            title = {
                when(isSearchFilterOrderBarStateDefault) {
                    true -> stringResource(R.string.route_podcast_empty_title)
                    false -> stringResource(R.string.route_podcast_search_empty_title)
                }
            },
        ) {
            Text(
                text = when(isSearchFilterOrderBarStateDefault) {
                    true -> stringResource(R.string.route_podcast_empty_text)
                    false -> stringResource(R.string.route_podcast_search_empty_text)
                },
                textAlign = TextAlign.Center
            )
        }
    }

    items(
        count = episodePager.itemCount,
        key = episodePager.itemKey { "EPISODE:${it.episode.id}" },
        contentType = { "episode" }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateItem(
    fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    fadeOutSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
),
            color = UiColors.page
        ) {
            episodePager[it]?.let { episodeBundle ->
                val isSelected = episodeBundle.episode.id in selectedEpisodeIds
                val inQueue = episodeBundle.episode.id in queueEpisodeIds
                val groupBySeason = hasSeasons && vm.searchFilterOrderBarState.groupBySeason.value
                val currentSeason = episodeBundle.episode.season
                val prevLoaded = if (it > 0) episodePager.peek(it - 1) else null
                val nextLoaded = if (it < episodePager.itemCount - 1) episodePager.peek(it + 1) else null
                val isFirstInSeason = groupBySeason && (it == 0 || (prevLoaded != null && prevLoaded.episode.season != currentSeason))
                val isLastInSeason = groupBySeason && (it == episodePager.itemCount - 1 || (nextLoaded != null && nextLoaded.episode.season != currentSeason))
                val rowIndex = if (!groupBySeason) {
                    it
                } else when {
                    isFirstInSeason && isLastInSeason -> 0
                    isFirstInSeason -> 0
                    isLastInSeason -> 2
                    else -> 1
                }
                val rowCount = if (!groupBySeason) {
                    episodePager.itemCount
                } else if (isFirstInSeason && isLastInSeason) {
                    1
                } else {
                    3
                }

                Column {
                    if (isFirstInSeason) {
                        Text(
                            text = if (currentSeason != null) {
                                stringResource(R.string.podcast_season_number, currentSeason)
                            } else {
                                stringResource(R.string.podcast_other_episodes)
                            },
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(
                                    start = UiSpacing.screen,
                                    end = UiSpacing.screen,
                                    top = if (it == 0) 8.dp else 16.dp,
                                    bottom = 6.dp
                                )
                                .semantics { heading() }
                        )
                    }

                Box(
                    Modifier
                ) {
                    val markedAsPlayed = stringResource(R.string.snackbar_marked_as_played)
                    val markedAsUnplayed = stringResource(R.string.snackbar_marked_as_unplayed)
                    val isCurrentlyPlayed = episodeBundle.playState?.played == true

                    SwipeableItem(
                        snackbarHostState = vm.snackbarHostState,
                        scope = scope,
                        shape = app.hushpod.ui.component.model.episode.episodeRowShape(rowIndex, rowCount),

                        startAction = app.hushpod.ui.component.common.swipeable.buildEpisodeSwipeAction(
                            actionType = itemSwipeRightAction,
                            bundle = episodeBundle,
                            playerVm = playerVm,
                            inQueue = inQueue,
                            onMarkPlayed = { markPlayed ->
                                if (markPlayed) {
                                    vm.markAsPlayed(episodeBundle)
                                    playerVm.removeEpisodeFromPlaybackAndQueue(episodeBundle.episode.id)
                                } else vm.markAsUnplayed(episodeBundle)
                            }
                        ),
                        secondaryStartAction = app.hushpod.ui.component.common.swipeable.buildEpisodeSwipeAction(
                            actionType = app.hushpod.ui.component.common.swipeable.consolidateSecondarySwipeAction(
                                primary = itemSwipeRightAction,
                                secondary = secondaryRightType,
                                inQueue = inQueue
                            ),
                            bundle = episodeBundle,
                            playerVm = playerVm,
                            inQueue = inQueue,
                            onMarkPlayed = { markPlayed ->
                                if (markPlayed) {
                                    vm.markAsPlayed(episodeBundle)
                                    playerVm.removeEpisodeFromPlaybackAndQueue(episodeBundle.episode.id)
                                } else vm.markAsUnplayed(episodeBundle)
                            }
                        ),
                        endAction = app.hushpod.ui.component.common.swipeable.buildEpisodeSwipeAction(
                            actionType = itemSwipeLeftAction,
                            bundle = episodeBundle,
                            playerVm = playerVm,
                            inQueue = inQueue,
                            onMarkPlayed = { markPlayed ->
                                if (markPlayed) {
                                    vm.markAsPlayed(episodeBundle)
                                    playerVm.removeEpisodeFromPlaybackAndQueue(episodeBundle.episode.id)
                                } else vm.markAsUnplayed(episodeBundle)
                            }
                        ),
                        secondaryEndAction = app.hushpod.ui.component.common.swipeable.buildEpisodeSwipeAction(
                            actionType = app.hushpod.ui.component.common.swipeable.consolidateSecondarySwipeAction(
                                primary = itemSwipeLeftAction,
                                secondary = secondaryLeftType,
                                inQueue = inQueue
                            ),
                            bundle = episodeBundle,
                            playerVm = playerVm,
                            inQueue = inQueue,
                            onMarkPlayed = { markPlayed ->
                                if (markPlayed) {
                                    vm.markAsPlayed(episodeBundle)
                                    playerVm.removeEpisodeFromPlaybackAndQueue(episodeBundle.episode.id)
                                } else vm.markAsUnplayed(episodeBundle)
                            }
                        ),
                        content = {
                            PodcastEpisodeListItem(
                                bundle = episodeBundle,
                                index = rowIndex,
                                count = rowCount,
                                isSelected = isSelected,
                                showArtwork = false,
                                horizontalPadding = UiSpacing.screen,
                                tint = tint,
                                colors = androidx.compose.material3.ListItemDefaults.colors(
                                    containerColor = UiColors.page
                                ),
                                inQueue = inQueue,
                                playerVm = playerVm,
                                onLongClick = {
                                    onToggleSelection(episodeBundle.episode.id)
                                },
                                onClick = {
                                    if(selectedEpisodeIds.isNotEmpty()) {
                                        onToggleSelection(episodeBundle.episode.id)
                                    } else {
                                        onClickEpisode(episodeBundle.episode)
                                    }
                                }
                            )
                        },
                    )
                }
                }
            }
        }
    }

    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = UiColors.page
        ) {
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun LazyListScope.podcastDetailViewInfoDestination(
    podcast: PodcastModel
) {
    item(
        key = "INFO"
    ) {
        val uriHandler = LocalUriHandler.current

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .animateItem(
    fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
    placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    fadeOutSpec = MaterialTheme.motionScheme.defaultEffectsSpec()
),
            color = UiColors.page
        ) {
            Column(
                Modifier.padding(16.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp)),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    val parsedDesc = remember(podcast.origin, podcast.description) {
                        AnnotatedString.fromHtml(
                            htmlString = podcast.description.replace("\n", "<br>")
                        )
                    }
                    SelectionContainer {
                        Text(
                            modifier = Modifier
                                .padding(16.dp),
                            text = parsedDesc
                        )
                    }
                }

                val categories = remember(podcast.categoriesJson) {
                    app.hushpod.api.rss.PodcastMetadataJson.decodeStrings(podcast.categoriesJson)
                }
                val persons = remember(podcast.personsJson) {
                    app.hushpod.api.rss.PodcastMetadataJson.decodePersons(podcast.personsJson)
                }
                val funding = remember(podcast.fundingJson) {
                    app.hushpod.api.rss.PodcastMetadataJson.decodeFunding(podcast.fundingJson)
                }

                if (categories.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    app.hushpod.ui.component.model.podcast.PodcastCategoriesText(
                        categories = categories,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                if (persons.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    app.hushpod.ui.component.model.podcast.PodcastPersonsRow(
                        persons = persons,
                        onClickUrl = { uriHandler.openUri(it) }
                    )
                }

                Spacer(Modifier.height(16.dp))

                DetailsList(
                    items = buildList {
                        funding.forEach { item ->
                            add(
                                DetailsListItemModel(
                                    icon = Icons.Rounded.Favorite,
                                    label = R.string.common_support,
                                    value = item.label.ifBlank { item.url },
                                    onClick = {
                                        uriHandler.openUri(item.url)
                                    }
                                )
                            )
                        }
                        add(
                            DetailsListItemModel(
                                icon = Icons.Rounded.Link,
                                label = R.string.common_source,
                                value = podcast.link,
                                onClick = {
                                    uriHandler.openUri(podcast.link)
                                }
                            )
                        )
                        add(
                            DetailsListItemModel(
                                icon = Icons.Rounded.RssFeed,
                                label = R.string.common_rss_feed,
                                value = podcast.fetchFeedUrl()
                            )
                        )
                        add(
                            DetailsListItemModel(
                                icon = Icons.Rounded.Language,
                                label = R.string.common_language_code,
                                value = podcast.languageCode
                            )
                        )
                        add(
                            DetailsListItemModel(
                                icon = Icons.Rounded.DataUsage,
                                label = R.string.common_data_usage_per_update,
                                value = formatFileSize(podcast.fileSize)
                            )
                        )
                    }
                )
            }
        }
    }
}