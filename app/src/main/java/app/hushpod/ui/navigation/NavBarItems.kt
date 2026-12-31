package app.hushpod.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import app.hushpod.R
import app.hushpod.ui.component.ui.UiIcons
import kotlinx.serialization.Serializable

@Serializable
enum class NavBarItems(
    val label: Int,
    /** Filled: the selected tab (and Settings' tab picker). */
    val icon: ImageVector,
    /** D7: outlined, for tabs that aren't selected. */
    val unselectedIcon: ImageVector,
    val navKey: NavKey,
    val displayTitle: String
) {
    // The names are saved in settings, so HOME and LIBRARY keep them. Their labels follow Pocket Casts.
    HOME(R.string.route_podcasts, UiIcons.Grid, UiIcons.Grid, Home, "Podcasts"),
    SCANNER(R.string.route_scanner, Icons.Rounded.Radio, Icons.Outlined.Radio, Scanner, "Scanner"),
    DISCOVER(R.string.route_discover, Icons.Rounded.Search, Icons.Rounded.Search, Discover, "Discover"),
    LIBRARY(R.string.route_playlists, Icons.AutoMirrored.Rounded.FormatListBulleted, Icons.AutoMirrored.Outlined.FormatListBulleted, Library, "Playlists"),
    UP_NEXT(R.string.route_up_next, UiIcons.UpNext, UiIcons.UpNext, UpNext, "Up Next"),
    PROFILE(R.string.route_profile, Icons.Outlined.Person, Icons.Outlined.Person, Profile, "Profile"),
    NEW_EPISODES(R.string.route_new_episodes, Icons.Rounded.NewReleases, Icons.Outlined.NewReleases, NewEpisodes, "New episodes"),
    CONTINUE_PLAYING(R.string.route_continue_playing, Icons.Rounded.PauseCircle, Icons.Outlined.PauseCircle, ContinuePlaying, "Continue playing"),
    DOWNLOADS(R.string.route_downloads, Icons.Rounded.DownloadForOffline, Icons.Outlined.DownloadForOffline, Downloads, "Downloads"),
    HISTORY(R.string.route_history, Icons.Rounded.History, Icons.Outlined.History, History, "History"),
    PROCESSING(R.string.route_processing, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, Processing, "Processing");

    companion object {
        const val MAX_ITEMS = 6

        /** The Pocket Casts tabs, in the Pocket Casts order, with Processing in the middle. */
        val DEFAULT_ITEMS = listOf(HOME, LIBRARY, PROCESSING, DISCOVER, UP_NEXT, PROFILE)
        val DEFAULT_RAW = serializeList(DEFAULT_ITEMS)

        fun parseList(raw: String): kotlin.collections.List<NavBarItems> {
            val parsed = raw.split(",")
                .mapNotNull { name -> runCatching { valueOf(name.trim()) }.getOrNull() }
                .distinct()
            return if (parsed.size >= 2) parsed.take(MAX_ITEMS) else DEFAULT_ITEMS
        }

        /**
         * Adds Processing, in the middle, to a bar that was saved before that tab existed.
         * A full bar stays as it is.
         */
        fun withProcessingTab(raw: String): String {
            val names = names(raw)
            if (PROCESSING.name in names || names.size >= MAX_ITEMS) return raw
            return processingInMiddle((names + PROCESSING.name).joinToString(","))
        }

        /** Moves Processing to the middle: the third of five or six tabs. Adds and removes no tab. */
        fun processingInMiddle(raw: String): String {
            val names = names(raw)
            if (PROCESSING.name !in names) return raw
            val others = names - PROCESSING.name
            val middle = others.size / 2
            return (others.take(middle) + PROCESSING.name + others.drop(middle)).joinToString(",")
        }

        private fun names(raw: String) = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }

        fun serializeList(items: kotlin.collections.List<NavBarItems>): String {
            return items.distinct().take(MAX_ITEMS).joinToString(",") { it.name }
        }
    }
}