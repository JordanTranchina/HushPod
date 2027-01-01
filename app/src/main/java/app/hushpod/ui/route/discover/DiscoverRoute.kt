package app.hushpod.ui.route.discover

import app.hushpod.Features
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.hushpod.R
import app.hushpod.api.model.PodcastPreviewModel
import app.hushpod.ui.component.layout.ErrorLayout
import app.hushpod.ui.component.layout.LoadingLayout
import app.hushpod.ui.component.media.FloatingMediaPlayerSpacer
import app.hushpod.ui.component.ui.UiArtwork
import app.hushpod.ui.component.ui.UiChip
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiListRow
import app.hushpod.ui.component.ui.UiRadius
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.component.ui.contrastRatio
import app.hushpod.ui.component.ui.hasArtworkColor
import app.hushpod.ui.dialog.CountryCodeSelectorDialog
import app.hushpod.ui.dialog.ShimmerAsyncImage
import app.hushpod.ui.dialog.bottomsheet.PodcastPreviewBottomSheet
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.helper.LocalSettingsRepository
import app.hushpod.ui.vm.discover.DiscoverViewModel
import app.hushpod.ui.vm.discover.State
import app.hushpod.ui.vm.discover.Topics
import app.hushpod.utils.getCountryCode
import coil3.asDrawable
import coil3.compose.AsyncImagePainter
import com.materialkolor.ktx.themeColorOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DiscoverRoute(
    onClickPodcast: (origin: String) -> Unit,
    onClickAddPodcast: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    val context = LocalContext.current

    val settingsRepository = LocalSettingsRepository.current
    val disableApplePodcastsApi = settingsRepository.privacy.disableApplePodcastsApi
        .collectAsState(false)

    val defaultCountryCode = remember { getCountryCode(context) }
    val discoverCountryCode = settingsRepository.behavior.getDiscoverCountryCode(defaultCountryCode)
        .collectAsState(defaultCountryCode)

    val textFieldState = rememberTextFieldState()
    val searchBarState = rememberSearchBarState()

    if(disableApplePodcastsApi.value) {
        Scaffold(
            topBar = {
                DiscoverSearch(
                    countryCode = discoverCountryCode.value,
                    textFieldState = textFieldState,
                    searchBarState = searchBarState,
                    actions = {
                        IconButton(onClick = onClickAddPodcast) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.common_action_add)
                            )
                        }
                    },
                    onClickPodcast = onClickPodcast
                )
            }
        ) { inset ->
            Box(
                modifier = Modifier
                    .padding(inset)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                app.hushpod.ui.component.layout.InfoLayout(
                    icon = Icons.Rounded.Language,
                    title = { "Apple Podcasts charts disabled" }
                ) {
                    Text(
                        text = "Search above using Podcast Index, or add a podcast directly by RSS URL.",
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    androidx.compose.material3.Button(
                        onClick = onClickAddPodcast,
                        modifier = Modifier.padding(top = 12.dp)
                    ) {
                        Text("Add by RSS URL")
                    }
                }
            }
        }
        return
    }

    val vm = viewModel<DiscoverViewModel>()
    var topicIndex by rememberSaveable { mutableIntStateOf(Topics.ALL.ordinal) }

    val db = LocalDatabase.current
    val subscriptions by remember(db) { db.podcastSubscriptions().allByNewEpisodesFlow() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    // The chart has no feed address, so a show counts as the same by its name and author.
    val subscribedKeys = remember(subscriptions) {
        subscriptions.map { discoverKey(it.podcast.fetchTitle(), it.podcast.author) }.toSet()
    }

    val showCountryCodeSelector = remember { mutableStateOf(false) }

    LaunchedEffect(discoverCountryCode.value, topicIndex) {
        vm.show(countryCode = discoverCountryCode.value, index = topicIndex)
    }

    Scaffold(
        containerColor = UiColors.page,
        topBar = {
            DiscoverSearch(
                countryCode = discoverCountryCode.value,

                textFieldState = textFieldState,
                searchBarState = searchBarState,
                onClickPodcast = onClickPodcast
            )
        }
    ) { inset ->
        val state = vm.states[topicIndex]
        LazyColumn(
            modifier = Modifier
                .padding(inset)
                .fillMaxSize()
        ) {
            item(key = "TOPICS") {
                TopicChips(selectedIndex = topicIndex, onSelect = { topicIndex = it })
            }

            when (state) {
                is State.Done -> {
                    val featured = state.result.take(FEATURED_COUNT)
                    val rest = state.result.drop(FEATURED_COUNT)
                    if (featured.isNotEmpty()) item(key = "FEATURED:$topicIndex") {
                        FeaturedPodcasts(podcasts = featured, onClick = vm::clickPodcastPreview)
                    }
                    if (rest.isNotEmpty()) item(key = "TRENDING_HEADER") {
                        Text(
                            text = stringResource(R.string.discover_trending),
                            style = UiText.pageTitle.copy(fontSize = 22.sp, lineHeight = 28.sp),
                            color = UiColors.foreground,
                            modifier = Modifier
                                .padding(start = UiSpacing.screen, top = 24.dp, bottom = 8.dp)
                                .semantics { heading() }
                        )
                    }
                    items(
                        count = rest.size,
                        key = { "$topicIndex:${rest[it].fetchUrl}" },
                        contentType = { "trending" }
                    ) {
                        val podcast = rest[it]
                        TrendingRow(
                            podcast = podcast,
                            subscribed = discoverKey(podcast.title, podcast.author) in subscribedKeys,
                            onClick = { vm.clickPodcastPreview(podcast) }
                        )
                    }
                }

                is State.Error -> item(key = "ERROR") {
                    Box(Modifier.fillParentMaxHeight(0.6f)) {
                        ErrorLayout { Text(state.error) }
                    }
                }

                else -> item(key = "LOADING") {
                    Box(Modifier.fillParentMaxHeight(0.6f)) { LoadingLayout() }
                }
            }

            item(key = "ACTIONS") {
                Spacer(Modifier.height(24.dp))
                UiSeparator()
                if (Features.DISCOVER_COUNTRY) UiListRow(
                    title = stringResource(
                        R.string.discover_region,
                        java.util.Locale("", discoverCountryCode.value).displayCountry
                            .ifBlank { discoverCountryCode.value.uppercase() }
                    ),
                    minHeight = 60.dp,
                    contentSpacing = 24.dp,
                    leading = { Icon(Icons.Rounded.Language, null, tint = UiColors.accent) },
                    onClick = { showCountryCodeSelector.value = true }
                )
                if (Features.DISCOVER_COUNTRY) UiSeparator()
                UiListRow(
                    title = stringResource(R.string.discover_add_feed),
                    minHeight = 60.dp,
                    contentSpacing = 24.dp,
                    leading = { Icon(Icons.Rounded.RssFeed, null, tint = UiColors.accent) },
                    onClick = onClickAddPodcast
                )
                UiSeparator()
                FloatingMediaPlayerSpacer(16.dp)
            }
        }
    }

    PodcastPreviewBottomSheet(
        state = vm.previewBottomSheetState,
        onOpenPodcast = {
            onClickPodcast(it.origin)
        }
    )

    if(showCountryCodeSelector.value) CountryCodeSelectorDialog(
        value = discoverCountryCode.value,
        onValueChange = {
            scope.launch {
                settingsRepository.behavior.setDiscoverCountryCode(it)
            }
        },
        onDismiss = {
            showCountryCodeSelector.value = false
        }
    )
}

private const val FEATURED_COUNT = 6

private fun discoverKey(title: String, author: String): String =
    "${title.trim().lowercase()}|${author.trim().lowercase()}"

/** "All categories" with every topic in its menu, then the topics themselves. */
@Composable
private fun TopicChips(selectedIndex: Int, onSelect: (Int) -> Unit) {
    var showMenu by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    // The selected topic moves to the start of the row, so show the start.
    LaunchedEffect(selectedIndex) { scrollState.animateScrollTo(0) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = UiSpacing.screen, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box {
            UiChip(
                label = stringResource(R.string.discover_all_categories),
                selected = false,
                trailingIcon = Icons.Rounded.KeyboardArrowDown,
                onClick = { showMenu = true }
            )
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                Topics.entries.forEach { topic ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    if (topic == Topics.ALL) R.string.discover_all_categories else topic.label
                                )
                            )
                        },
                        trailingIcon = if (topic.ordinal == selectedIndex) {
                            { Icon(Icons.Rounded.Check, contentDescription = null, tint = UiColors.accent) }
                        } else null,
                        onClick = {
                            showMenu = false
                            onSelect(topic.ordinal)
                        }
                    )
                }
            }
        }
        // The selected topic comes first, so it is on the screen after a choice in the menu.
        Topics.entries
            .filter { it != Topics.ALL }
            .sortedByDescending { it.ordinal == selectedIndex }
            .forEach { topic ->
                val selected = topic.ordinal == selectedIndex
                UiChip(
                    label = stringResource(topic.label),
                    selected = selected,
                    onClick = { onSelect(if (selected) Topics.ALL.ordinal else topic.ordinal) }
                )
            }
    }
}

/** The first shows of the chart as large cards, one per page. */
@Composable
private fun FeaturedPodcasts(
    podcasts: List<PodcastPreviewModel>,
    onClick: (PodcastPreviewModel) -> Unit
) {
    val pagerState = rememberPagerState { podcasts.size }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = UiSpacing.screen),
            pageSpacing = 8.dp,
            flingBehavior = app.hushpod.ui.component.common.rememberSingleBouncePagerFlingBehavior(pagerState)
        ) { page ->
            FeaturedCard(podcasts[page], onClick = { onClick(podcasts[page]) })
        }
        Row(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(podcasts.size) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(
                            UiColors.foreground.copy(alpha = if (it == pagerState.currentPage) 1f else 0.3f),
                            CircleShape
                        )
                )
            }
        }
    }
}

@Composable
private fun FeaturedCard(podcast: PodcastPreviewModel, onClick: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var seed by rememberSaveable(podcast.imageUrl) { mutableIntStateOf(0) }
    val background by animateColorAsState(
        targetValue = if (hasArtworkColor(seed)) featuredBackground(seed) else Color(0xFF3C3F41),
        label = "featuredBackground"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(UiRadius.control)
            .drawBehind { drawRect(background) }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShimmerAsyncImage(
            modifier = Modifier
                .size(120.dp)
                .clip(UiRadius.artwork),
            model = podcast.imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onState = { state ->
                if (seed == 0 && state is AsyncImagePainter.State.Success) {
                    val image = state.result.image
                    scope.launch(Dispatchers.Default) {
                        seed = runCatching {
                            image.asDrawable(context.resources).toBitmap()
                                .copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                                .asImageBitmap().themeColorOrNull()?.toArgb()
                        }.getOrNull() ?: -1
                    }
                }
            }
        )
        Spacer(Modifier.width(16.dp))
        // White on a card that is always dark, in both themes.
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = podcast.title,
                style = UiText.menu,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = podcast.author,
                style = UiText.rowSubtitle,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The artwork's color, dark enough for white text. */
private fun featuredBackground(seed: Int): Color {
    var color = Color(seed)
    while (contrastRatio(Color.White, color) < 5.5f) color = lerp(color, Color.Black, 0.1f)
    return color
}

@Composable
private fun TrendingRow(podcast: PodcastPreviewModel, subscribed: Boolean, onClick: () -> Unit) {
    UiListRow(
        title = podcast.title,
        subtitle = podcast.author,
        minHeight = 72.dp,
        onClick = onClick,
        leading = { UiArtwork(model = podcast.imageUrl, size = 56.dp) },
        trailing = {
            Icon(
                imageVector = if (subscribed) Icons.Rounded.Check else Icons.Rounded.Add,
                contentDescription = stringResource(
                    if (subscribed) R.string.discover_subscribed else R.string.common_action_subscribe
                ),
                tint = if (subscribed) UiColors.success else UiColors.icon,
                modifier = Modifier.size(24.dp)
            )
        }
    )
}
