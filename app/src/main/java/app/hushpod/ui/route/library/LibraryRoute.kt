package app.hushpod.ui.route.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeModel
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.media.LocalFloatingMediaPlayerShown
import app.hushpod.ui.component.ui.UiArtworkMosaic
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiListRow
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.component.ui.UiTopBar
import app.hushpod.ui.dialog.bottomsheet.ListCreateBottomSheet
import app.hushpod.ui.dialog.bottomsheet.media.MediaPlayerQueueBottomSheet
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.navigation.NavBarItems
import app.hushpod.ui.navigation.isNavBarItemShown
import app.hushpod.ui.vm.DownloadsViewModel
import app.hushpod.ui.vm.HistoryViewModel
import app.hushpod.ui.vm.MediaPlayerViewModel
import app.hushpod.ui.vm.home.ContinuePlayingViewModel
import app.hushpod.ui.vm.home.NewEpisodesViewModel
import app.hushpod.ui.vm.library.LibraryViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryRoute(
    onClickDownloads: () -> Unit,
    onClickHistory: () -> Unit,
    onClickContinuePlaying: () -> Unit,
    onClickNewEpisodes: () -> Unit,

    onClickPodcast: (origin: String) -> Unit,
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit,
    onClickList: (listId: Int) -> Unit
) {
    val db = LocalDatabase.current
    val vm = viewModel { LibraryViewModel(db) }
    val playerVm = viewModel<MediaPlayerViewModel>()

    val systemLists = vm.systemLists.collectAsLazyPagingItems()
    val nonSystemLists = vm.nonSystemLists.collectAsLazyPagingItems()

    val continuePlayingVm = viewModel { ContinuePlayingViewModel(db) }
    val newEpisodesVm = viewModel { NewEpisodesViewModel(db) }

    val continuePlayingPager =
        remember { continuePlayingVm.continuePlaying }.collectAsLazyPagingItems()
    val newEpisodesPager = remember { newEpisodesVm.newEpisodes }.collectAsLazyPagingItems()

    val upNextTabShown = isNavBarItemShown(NavBarItems.UP_NEXT)
    val profileTabShown = isNavBarItemShown(NavBarItems.PROFILE)

    // Loaded only when their rows are shown.
    val downloadsCount = if (profileTabShown) 0 else {
        viewModel { DownloadsViewModel(db) }.downloads.collectAsLazyPagingItems().itemCount
    }
    val historyCount = if (profileTabShown) 0 else {
        viewModel { HistoryViewModel(db) }.historyElements.collectAsLazyPagingItems().itemCount
    }

    var showUpNextSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val floatingMediaPlayerShown = LocalFloatingMediaPlayerShown.current

    Scaffold(
        topBar = {
            UiTopBar(
                title = stringResource(R.string.route_playlists),
                actions = {
                    UiIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.common_action_create),
                        onClick = { vm.showListCreateBottomSheet.value = true }
                    )
                }
            )
        }
    ) { inset ->
        // Up Next, Downloads and History have their own place. Show them here only for a custom
        // bottom bar without those tabs.
        val smartFilters = buildList {
            if (!upNextTabShown) add(
                Triple(
                    stringResource(R.string.route_up_next),
                    Icons.AutoMirrored.Rounded.PlaylistPlay,
                    playerVm.queue.size to { showUpNextSheet = true }
                )
            )
            add(
                Triple(
                    stringResource(R.string.route_new_episodes),
                    Icons.Rounded.NewReleases,
                    newEpisodesPager.itemCount to onClickNewEpisodes
                )
            )
            add(
                Triple(
                    stringResource(R.string.route_continue_playing),
                    Icons.Rounded.Pause,
                    continuePlayingPager.itemCount to onClickContinuePlaying
                )
            )
            if (!profileTabShown) {
                add(
                    Triple(
                        stringResource(R.string.route_downloads),
                        Icons.Rounded.Download,
                        downloadsCount to onClickDownloads
                    )
                )
                add(
                    Triple(
                        stringResource(R.string.route_history),
                        Icons.Rounded.History,
                        historyCount to onClickHistory
                    )
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .padding(inset)
                .fillMaxSize()
        ) {
            items(smartFilters.size) { index ->
                val (title, icon, countAndClick) = smartFilters[index]
                val (count, onClick) = countAndClick
                PlaylistRow(
                    title = title,
                    subtitle = stringResource(R.string.playlist_kind_smart),
                    icon = icon,
                    count = count,
                    onClick = onClick
                )
            }

            items(
                count = systemLists.itemCount,
                key = systemLists.itemKey { "LIST:${it.id}" },
                contentType = { "playlist" }
            ) { idx ->
                systemLists[idx]?.let { list ->
                    val systemList = list.systemList()
                    PlaylistRow(
                        title = systemList?.label?.let { stringResource(it) } ?: list.name,
                        subtitle = stringResource(R.string.playlist_kind_smart),
                        icon = systemList?.icon ?: Icons.AutoMirrored.Rounded.FormatListBulleted,
                        images = list.getImageUrls(),
                        count = list.itemCount,
                        onClick = { onClickList(list.id) }
                    )
                }
            }

            items(
                count = nonSystemLists.itemCount,
                key = nonSystemLists.itemKey { "LIST:${it.id}" },
                contentType = { "playlist" }
            ) { idx ->
                nonSystemLists[idx]?.let { list ->
                    PlaylistRow(
                        title = list.name,
                        subtitle = stringResource(R.string.playlist_kind_manual),
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        images = list.getImageUrls(),
                        count = list.itemCount,
                        onClick = { onClickList(list.id) }
                    )
                }
            }

            if (floatingMediaPlayerShown) {
                item {
                    FloatingMediaPlayerSpacer()
                }
            }
        }
    }

    if (vm.showListCreateBottomSheet.value) ListCreateBottomSheet {
        vm.showListCreateBottomSheet.value = false
    }

    // B7: this scope lives as long as the route, not the sheet.  The sheet's own scope was cancelled
    // as soon as the sheet closed, usually before the episode lookup finished, so nothing opened.
    val upNextDb = LocalDatabase.current
    val upNextScope = androidx.compose.runtime.rememberCoroutineScope()
    if (showUpNextSheet) {
        MediaPlayerQueueBottomSheet(
            onOpenEpisode = { _, episodeId ->
                upNextScope.launch {
                    val bundle = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        upNextDb.podcastEpisodes().getSyncNullable(episodeId)
                    }
                    showUpNextSheet = false
                    if (bundle != null) onClickEpisode(bundle.episode)
                }
            },
            onDismiss = { showUpNextSheet = false }
        )
    }
}

@Composable
private fun PlaylistRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    count: Int,
    images: List<String> = emptyList(),
    onClick: () -> Unit
) {
    Column {
        UiListRow(
            title = title,
            subtitle = subtitle,
            titleStyle = UiText.label,
            onClick = onClick,
            leading = { UiArtworkMosaic(images = images, icon = icon, size = 56.dp) },
            trailing = {
                Text(
                    text = count.toString(),
                    style = UiText.rowTitle,
                    color = UiColors.mutedForeground
                )
                Spacer(Modifier.width(6.dp))
                // D7: auto-mirrored, so it points the right way in right-to-left languages.
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                    contentDescription = null,
                    tint = UiColors.icon
                )
            }
        )
        UiSeparator(Modifier.padding(start = UiSpacing.screen))
    }
}
