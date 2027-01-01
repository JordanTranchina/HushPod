package app.hushpod.ui.route.profile

import app.hushpod.Features
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hushpod.R
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiStat
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.component.ui.UiTopBar
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.navigation.NavBarItems
import app.hushpod.ui.navigation.isNavBarItemShown

/** The Profile tab: totals and the listener's own lists, with Settings in the top bar. */
@Composable
fun ProfileRoute(
    onClickSettings: () -> Unit,
    onClickDownloads: () -> Unit,
    onClickHistory: () -> Unit,
    onClickProcessing: () -> Unit,
    onClickFavorites: () -> Unit
) {
    val db = LocalDatabase.current
    val subscriptions by remember(db) { db.podcastSubscriptions().observeCount() }
        .collectAsStateWithLifecycle(initialValue = null)
    val played by remember(db) { db.podcastEpisodePlayStates().observePlayedCount() }
        .collectAsStateWithLifecycle(initialValue = null)
    val inProgress by remember(db) { db.podcastEpisodePlayStates().observeInProgressCount() }
        .collectAsStateWithLifecycle(initialValue = null)

    val stats = listOf(
        subscriptions to R.string.route_podcasts,
        played to R.string.profile_stat_played,
        inProgress to R.string.profile_stat_in_progress
    )
    val processingTabShown = isNavBarItemShown(NavBarItems.PROCESSING)
    val rows = listOfNotNull(
        Triple(R.string.route_downloads, Icons.Rounded.Download, onClickDownloads),
        Triple(R.string.system_lists_favorites_label, Icons.Rounded.StarBorder, onClickFavorites).takeIf { Features.FAVORITES },
        Triple(R.string.route_history, Icons.Rounded.History, onClickHistory),
        Triple(R.string.route_processing, Icons.Rounded.GraphicEq, onClickProcessing).takeUnless { processingTabShown }
    )

    Scaffold(
        containerColor = UiColors.page,
        topBar = {
            UiTopBar(
                title = stringResource(R.string.route_profile),
                actions = {
                    UiIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.route_settings),
                        onClick = onClickSettings
                    )
                }
            )
        }
    ) { inset ->
        LazyColumn(
            modifier = Modifier
                .padding(inset)
                .fillMaxSize()
        ) {
            item(key = "STATS") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp, horizontal = UiSpacing.screen)
                ) {
                    stats.forEach { (value, label) ->
                        UiStat(
                            value = value?.toString() ?: "–",
                            label = stringResource(label),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                UiSeparator()
            }
            items(rows.size) { index ->
                val (label, icon, onClick) = rows[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = onClick)
                        .heightIn(min = 60.dp)
                        .padding(horizontal = UiSpacing.screen),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = UiColors.accent, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(24.dp))
                    Text(stringResource(label), style = UiText.episodeTitle, color = UiColors.foreground)
                }
                UiSeparator()
            }
            item { FloatingMediaPlayerSpacer() }
        }
    }
}
