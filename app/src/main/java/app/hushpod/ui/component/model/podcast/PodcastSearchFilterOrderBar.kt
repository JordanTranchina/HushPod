package app.hushpod.ui.component.model.podcast

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.hushpod.R
import app.hushpod.api.db.dao.PodcastEpisodesFilter
import app.hushpod.api.db.dao.PodcastEpisodesOrder
import app.hushpod.api.db.dao.PodcastEpisodesOrderBy
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiIconButtonVariant
import app.hushpod.ui.component.ui.UiSearchInput
import app.hushpod.ui.component.ui.UiSpacing
import kotlinx.coroutines.delay

class PodcastSearchFilterOrderBarState(
    isSerial: Boolean = false,
    defaults: app.hushpod.EpisodeListDefaults = app.hushpod.EpisodeListDefaults()
) {

    /**
     * The show is `itunes:type` "serial": read oldest first, grouped by season when it has
     * seasons (unless the user turned off serial defaults in Settings).  It can become true after
     * the page opened, when a refresh brings the metadata.
     */
    var isSerial by mutableStateOf(isSerial)
        private set

    private var defaults by mutableStateOf(defaults)

    val defaultOrder: PodcastEpisodesOrder
        get() = if (isSerial && defaults.serialDefaults) {
            PodcastEpisodesOrder.ASCENDING
        } else {
            defaults.order
        }

    val searchQuery = mutableStateOf("")

    val filter = mutableStateSetOf<PodcastEpisodesFilter>()
    val negativeFilter = mutableStateSetOf<PodcastEpisodesFilter>()

    val orderBy = mutableStateOf(PodcastEpisodesOrderBy.DATE)
    val order = mutableStateOf(defaultOrder)
    val groupBySeason = mutableStateOf(false)
    val seasonOrderOverride = mutableStateOf<PodcastEpisodesOrder?>(null)

    private var defaultGroupBySeason by mutableStateOf(false)
    private var groupBySeasonChanged = false
    private var orderChanged = false
    private var hasSeasons = false

    val effectiveSeasonOrder: PodcastEpisodesOrder
        get() = seasonOrderOverride.value ?: when (defaults.seasonOrder) {
            app.hushpod.api.db.dao.SeasonOrder.DESCENDING -> PodcastEpisodesOrder.DESCENDING
            app.hushpod.api.db.dao.SeasonOrder.ASCENDING -> PodcastEpisodesOrder.ASCENDING
            app.hushpod.api.db.dao.SeasonOrder.MATCH_EPISODE -> order.value
        }

    fun setOrder(newOrder: PodcastEpisodesOrder) {
        orderChanged = true
        order.value = newOrder
    }

    fun toggleSeasonOrder() {
        val next = when (effectiveSeasonOrder) {
            PodcastEpisodesOrder.ASCENDING -> PodcastEpisodesOrder.DESCENDING
            PodcastEpisodesOrder.DESCENDING -> PodcastEpisodesOrder.ASCENDING
        }
        seasonOrderOverride.value = next
    }

    /** The "Group by season" chip.  After this, the automatic default leaves grouping alone. */
    fun setGroupBySeason(enabled: Boolean) {
        groupBySeasonChanged = true
        groupBySeason.value = enabled
    }

    /** Apply updated global defaults from Settings without overriding user choices in this session. */
    fun applyDefaults(newDefaults: app.hushpod.EpisodeListDefaults) {
        val prevDefaultOrder = defaultOrder
        defaults = newDefaults
        if (!orderChanged && orderBy.value == PodcastEpisodesOrderBy.DATE && order.value == prevDefaultOrder) {
            order.value = defaultOrder
        }
        if (hasSeasons) {
            val shouldGroup = newDefaults.groupBySeason || (isSerial && newDefaults.serialDefaults)
            defaultGroupBySeason = shouldGroup
            if (!groupBySeasonChanged) groupBySeason.value = shouldGroup
        }
    }

    /** The show turned out to be serial: oldest first, unless the order was already changed or serial defaults are off. */
    fun applySerialDefault() {
        if (isSerial) return
        val prevDefaultOrder = defaultOrder
        val orderUnchanged = !orderChanged &&
            orderBy.value == PodcastEpisodesOrderBy.DATE &&
            order.value == prevDefaultOrder
        isSerial = true
        if (orderUnchanged && defaults.serialDefaults) {
            order.value = PodcastEpisodesOrder.ASCENDING
        }
    }

    /** A show with seasons (serial or global group-by-season default): group by season, unless the chip was already used. */
    fun applySeasonGroupingDefault() {
        hasSeasons = true
        val shouldGroup = defaults.groupBySeason || (isSerial && defaults.serialDefaults)
        defaultGroupBySeason = shouldGroup
        if (!groupBySeasonChanged) groupBySeason.value = shouldGroup
    }

    @Composable
    fun isDefault(): State<Boolean> {
        return remember {
            derivedStateOf {
                searchQuery.value.isEmpty()
                        && filter.isEmpty()
                        && negativeFilter.isEmpty()
                        && orderBy.value == PodcastEpisodesOrderBy.DATE
                        && order.value == defaultOrder
                        && groupBySeason.value == defaultGroupBySeason
                        && seasonOrderOverride.value == null
            }
        }
    }

}

/** The search field above the episodes, with the button that opens the episode options. */
@Composable
fun PodcastEpisodeSearchRow(
    state: PodcastSearchFilterOrderBarState,
    onOpenOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf(state.searchQuery.value) }
    LaunchedEffect(state.searchQuery.value) {
        text = state.searchQuery.value
    }
    LaunchedEffect(text) {
        delay(300)
        state.searchQuery.value = text
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = UiSpacing.screen, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        UiSearchInput(
            modifier = Modifier.weight(1f),
            value = text,
            onValueChange = { text = it },
            placeholder = stringResource(R.string.podcast_search_episodes),
            onSearch = { state.searchQuery.value = text }
        )
        UiIconButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.common_more_options),
            onClick = onOpenOptions,
            variant = UiIconButtonVariant.Muted
        )
    }
}
