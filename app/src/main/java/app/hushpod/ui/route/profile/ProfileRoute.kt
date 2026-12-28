package app.hushpod.ui.route.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.hushpod.R
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.settings.SettingsListItem

/** The Profile tab: the listener's own lists, with Settings in the top bar. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProfileRoute(
    onClickSettings: () -> Unit,
    onClickDownloads: () -> Unit,
    onClickHistory: () -> Unit,
    onClickFavorites: () -> Unit
) {
    val rows = listOf(
        Triple(R.string.route_downloads, Icons.Rounded.Download, onClickDownloads),
        Triple(R.string.system_lists_favorites_label, Icons.Rounded.Star, onClickFavorites),
        Triple(R.string.route_history, Icons.Rounded.History, onClickHistory)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.route_profile),
                        modifier = Modifier.semantics { heading() }
                    )
                },
                actions = {
                    IconButton(onClick = onClickSettings) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.route_settings)
                        )
                    }
                }
            )
        }
    ) { inset ->
        LazyColumn(
            modifier = Modifier
                .padding(inset)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            items(rows.size) { index ->
                val (label, icon, onClick) = rows[index]
                SettingsListItem(
                    icon = { Icon(icon, contentDescription = null) },
                    label = stringResource(label),
                    index = index,
                    count = rows.size,
                    onClick = onClick
                )
            }
            item { FloatingMediaPlayerSpacer() }
        }
    }
}
