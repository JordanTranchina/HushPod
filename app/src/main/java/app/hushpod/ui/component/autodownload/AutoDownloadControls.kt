package app.hushpod.ui.component.autodownload

import app.hushpod.Features
import app.hushpod.api.db.model.SystemLists
import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hushpod.R
import app.hushpod.SCANNER_ENABLED_DEFAULT
import app.hushpod.SettingsRepository
import app.hushpod.api.db.AppDatabase
import app.hushpod.api.db.model.PodcastSubscriptionModel
import app.hushpod.automute.engine.DownloadAnalysisMethod
import app.hushpod.automute.engine.HushCastPrefs
import app.hushpod.automute.engine.ModelManager
import app.hushpod.background.work.AutoDownloadPolicy
import app.hushpod.scanner.StationPrewarmScheduler
import app.hushpod.ui.component.settings.SettingsSwitchListItem
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.helper.LocalSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PLAYLIST_COUNTS = listOf(0, 5, 10, 20, 50)
private val STATION_COUNTS = listOf(0, 3, 5, 10)

/** Why automatic downloads would not be scanned, or null when they are. */
@StringRes
private fun scanProblem(context: Context, method: DownloadAnalysisMethod): Int? = when {
    method == DownloadAnalysisMethod.SKIP_ANALYSIS -> R.string.auto_download_all_podcasts_analysis_skipped
    !HushCastPrefs.isWorkerActive(context) && !ModelManager(context).areWordMuteModelsReady() ->
        R.string.auto_download_all_podcasts_models_missing
    else -> null
}

/** The text under an auto-download control. It says so when the downloads would not be scanned. */
@Composable
fun autoDownloadDescription(on: Boolean, @StringRes whenOn: Int, @StringRes whenOff: Int): String {
    val context = LocalContext.current
    val method by remember(context) { HushCastPrefs.autoDownloadMethodFlow(context) }
        .collectAsStateWithLifecycle(HushCastPrefs.getAutoDownloadMethod(context))
    val problem by produceState<Int?>(null, on, method) {
        value = if (on) withContext(Dispatchers.IO) { scanProblem(context, method) } else null
    }
    return stringResource(if (on) problem ?: whenOn else whenOff)
}

/** The one switch that says if episodes are processed (scanned for ads) after they download. */
@Composable
fun AutoProcessDownloadsSwitch(index: Int, count: Int) {
    val context = LocalContext.current
    val method by remember(context) { HushCastPrefs.autoDownloadMethodFlow(context) }
        .collectAsStateWithLifecycle(HushCastPrefs.getAutoDownloadMethod(context))
    val on = method != DownloadAnalysisMethod.SKIP_ANALYSIS
    val modelsMissing by produceState(false, on) {
        value = on && withContext(Dispatchers.IO) {
            scanProblem(context, method) == R.string.auto_download_all_podcasts_models_missing
        }
    }
    SettingsSwitchListItem(
        checked = on,
        onCheckedChange = { HushCastPrefs.setAutoProcessDownloads(context, it) },
        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
        label = stringResource(R.string.auto_process_downloads),
        description = stringResource(
            when {
                !on -> R.string.auto_process_downloads_off
                modelsMissing -> R.string.auto_download_all_podcasts_models_missing
                else -> R.string.auto_process_downloads_on
            }
        ),
        index = index,
        count = count
    )
}

private suspend fun setPodcastAutoDownload(
    db: AppDatabase,
    settings: SettingsRepository,
    origin: String,
    allPodcasts: Boolean,
    enable: Boolean
) {
    when {
        allPodcasts -> settings.behavior.setAutoDownloadExcluded(origin, !enable)
        enable -> db.podcastSubscriptions().enableAutoDownload(origin)
        else -> db.podcastSubscriptions().disableAutoDownload(origin)
    }
}

/** The auto-download switch on a podcast's page. */
@Composable
fun PodcastAutoDownloadRow(subscription: PodcastSubscriptionModel, modifier: Modifier = Modifier) {
    val db = LocalDatabase.current
    val settings = LocalSettingsRepository.current
    val scope = rememberCoroutineScope()
    val all by settings.behavior.autoDownloadAllPodcasts.collectAsStateWithLifecycle(false)
    val excluded by settings.behavior.autoDownloadExcludedPodcasts.collectAsStateWithLifecycle(emptySet())
    val on = AutoDownloadPolicy.isEnabled(subscription.origin, all, excluded, subscription.enableAutoDownload)

    SwitchRow(
        modifier = modifier,
        title = stringResource(R.string.auto_download_all_podcasts),
        description = autoDownloadDescription(
            on = on,
            whenOn = R.string.auto_download_podcast_on,
            whenOff = R.string.auto_download_podcast_off
        ),
        icon = true,
        checked = on,
        onCheckedChange = {
            scope.launch { setPodcastAutoDownload(db, settings, subscription.origin, all, it) }
        }
    )
}

/** The auto-download choice at the top of a playlist. */
@Composable
fun PlaylistAutoDownloadRow(listId: Int, hasPodcasts: Boolean, modifier: Modifier = Modifier) {
    val settings = LocalSettingsRepository.current
    val scope = rememberCoroutineScope()
    val limits by settings.behavior.autoDownloadPlaylists.collectAsStateWithLifecycle(emptyMap())
    val count = limits[listId] ?: 0
    val description = autoDownloadDescription(
        on = count > 0,
        whenOn = R.string.auto_download_playlist_on,
        whenOff = R.string.auto_download_playlist_off
    )

    CountRow(
        modifier = modifier,
        title = stringResource(R.string.auto_download_title),
        description = if (hasPodcasts) {
            description + "\n" + stringResource(R.string.auto_download_playlist_has_podcasts)
        } else description,
        icon = true,
        // The list already has its own margin.
        horizontalPadding = 0.dp,
        count = count,
        options = PLAYLIST_COUNTS,
        onSelect = { scope.launch { settings.behavior.setAutoDownloadPlaylist(listId, it) } }
    )
}

/** Every podcast, playlist and station with its auto-download choice, in one place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoDownloadSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val db = LocalDatabase.current
    val settings = LocalSettingsRepository.current
    val scope = rememberCoroutineScope()

    val all by settings.behavior.autoDownloadAllPodcasts.collectAsStateWithLifecycle(false)
    val excluded by settings.behavior.autoDownloadExcludedPodcasts.collectAsStateWithLifecycle(emptySet())
    val limits by settings.behavior.autoDownloadPlaylists.collectAsStateWithLifecycle(emptyMap())
    val scannerOn by settings.scanner.scannerEnabled.collectAsStateWithLifecycle(SCANNER_ENABLED_DEFAULT)
    val podcasts by remember(db) { db.podcastSubscriptions().allByNewEpisodesFlow() }
        .collectAsStateWithLifecycle(emptyList())
    val lists by remember(db) { db.lists().observeAllLists() }.collectAsStateWithLifecycle(emptyList())
    val stations by remember(db) { db.stations().observeActiveStations() }
        .collectAsStateWithLifecycle(emptyList())

    val sortedPodcasts = remember(podcasts) {
        podcasts.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.podcast.fetchTitle() })
    }
    // The other system lists are filters with their own screens. They hold no playlist items.
    val playlists = remember(lists) { lists.filter {
            it.systemList()?.isSmartFilter != true && (Features.FAVORITES || it.systemList() != SystemLists.FAVORITES)
        } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = UiColors.background
    ) {
        LazyColumn(Modifier.fillMaxWidth()) {
            item(key = "podcasts") {
                SheetHeader(
                    title = stringResource(R.string.auto_download_section_podcasts),
                    description = stringResource(
                        if (sortedPodcasts.isEmpty()) R.string.auto_download_no_podcasts
                        else R.string.auto_download_section_podcasts_description
                    )
                )
            }
            items(sortedPodcasts, key = { "podcast:${it.subscription.origin}" }) { item ->
                val origin = item.subscription.origin
                SwitchRow(
                    title = item.podcast.fetchTitle(),
                    checked = AutoDownloadPolicy.isEnabled(
                        origin, all, excluded, item.subscription.enableAutoDownload
                    ),
                    onCheckedChange = {
                        scope.launch { setPodcastAutoDownload(db, settings, origin, all, it) }
                    }
                )
            }
            if (playlists.isNotEmpty()) {
                item(key = "playlists") {
                    SheetHeader(
                        title = stringResource(R.string.route_playlists),
                        description = stringResource(R.string.auto_download_section_playlists_description)
                    )
                }
                items(playlists, key = { "playlist:${it.id}" }) { list ->
                    CountRow(
                        title = list.systemList()?.let { stringResource(it.label) } ?: list.name,
                        count = limits[list.id] ?: 0,
                        options = PLAYLIST_COUNTS,
                        onSelect = {
                            scope.launch { settings.behavior.setAutoDownloadPlaylist(list.id, it) }
                        }
                    )
                }
            }
            // Stations belong to Scanner: they are hidden, and download nothing, while it is off.
            if (scannerOn && stations.isNotEmpty()) {
                item(key = "stations") {
                    SheetHeader(
                        title = stringResource(R.string.auto_download_section_stations),
                        description = stringResource(R.string.auto_download_section_stations_description)
                    )
                }
                items(stations, key = { "station:${it.station.id}" }) { details ->
                    CountRow(
                        title = details.station.name,
                        count = details.station.keepOfflineCount ?: 0,
                        options = STATION_COUNTS,
                        onSelect = { count ->
                            scope.launch {
                                db.stations().setKeepOfflineCount(details.station.id, count.takeIf { it > 0 })
                                if (count > 0) {
                                    StationPrewarmScheduler.enqueueAsync(
                                        context, onlyStationId = details.station.id
                                    )
                                }
                            }
                        }
                    )
                }
            }
            item(key = "end") { Spacer(Modifier.padding(16.dp)) }
        }
    }
}

@Composable
private fun SheetHeader(title: String, description: String) {
    Column(
        modifier = Modifier.padding(
            start = UiSpacing.screen, end = UiSpacing.screen, top = 20.dp, bottom = 8.dp
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            title,
            style = UiText.screenTitle,
            color = UiColors.foreground,
            modifier = Modifier.semantics { heading() }
        )
        Text(description, style = UiText.rowSubtitle, color = UiColors.mutedForeground)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: Boolean = false
) {
    ControlRow(
        modifier = modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        title = title,
        description = description,
        icon = icon,
        active = checked
    ) {
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun CountRow(
    title: String,
    count: Int,
    options: List<Int>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: Boolean = false,
    horizontalPadding: Dp = UiSpacing.screen
) {
    var open by remember { mutableStateOf(false) }
    ControlRow(
        modifier = modifier.clickable(role = Role.DropdownList) { open = true },
        title = title,
        description = description,
        icon = icon,
        active = count > 0,
        horizontalPadding = horizontalPadding
    ) {
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    countLabel(count),
                    style = UiText.rowSubtitle,
                    color = if (count > 0) UiColors.accent else UiColors.mutedForeground
                )
                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = UiColors.icon)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(countLabel(option)) },
                        trailingIcon = if (option == count) {
                            { Icon(Icons.Rounded.Check, contentDescription = null) }
                        } else null,
                        onClick = {
                            open = false
                            onSelect(option)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun countLabel(count: Int): String =
    if (count <= 0) stringResource(R.string.auto_download_off)
    else pluralStringResource(R.plurals.auto_download_next_episodes, count, count)

@Composable
private fun ControlRow(
    title: String,
    description: String?,
    icon: Boolean,
    active: Boolean,
    modifier: Modifier,
    horizontalPadding: Dp = UiSpacing.screen,
    control: @Composable () -> Unit
) {
    // The description goes below the control, so that a wide control doesn't squeeze it.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = horizontalPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon) {
                Icon(
                    Icons.Rounded.FileDownload,
                    contentDescription = null,
                    tint = if (active) UiColors.accent else UiColors.icon,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(16.dp))
            }
            Text(
                title,
                style = UiText.rowTitle,
                color = UiColors.foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            control()
        }
        if (description != null) {
            Text(
                description,
                style = UiText.rowSubtitle,
                color = UiColors.mutedForeground,
                modifier = Modifier.padding(start = if (icon) 40.dp else 0.dp, top = 2.dp)
            )
        }
    }
}
