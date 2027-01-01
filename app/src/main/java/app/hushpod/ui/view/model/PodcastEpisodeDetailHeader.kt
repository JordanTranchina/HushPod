package app.hushpod.ui.view.model

import app.hushpod.Features
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hushpod.R
import app.hushpod.api.db.model.PodcastEpisodeBundle
import app.hushpod.api.db.model.PodcastEpisodeModel
import app.hushpod.api.db.model.PodcastModel
import app.hushpod.ui.component.model.ContentFavoriteButton
import app.hushpod.ui.component.model.episode.PodcastEpisodeDownloadButton
import app.hushpod.ui.component.model.episode.PodcastEpisodeMarkAsPlayedButton
import app.hushpod.ui.component.model.episode.PodcastEpisodePlayButton
import app.hushpod.ui.component.model.episode.PodcastEpisodeProcessButton
import app.hushpod.ui.component.model.episode.PodcastEpisodeQueueButton
import app.hushpod.ui.component.model.episode.formatHoursMinutes
import app.hushpod.ui.component.model.podcast.ExplicitBadge
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiRadius
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText
import app.hushpod.ui.component.ui.rememberArtworkTint
import app.hushpod.ui.dialog.ShimmerAsyncImage
import app.hushpod.ui.formatEpisodeDate
import app.hushpod.ui.helper.LocalDatabase
import app.hushpod.ui.theme.LocalDarkTheme
import app.hushpod.ui.theme.expressiveMenuShape
import kotlinx.coroutines.launch

/** A pale form of the artwork color on a dark page, and a dark form of it on a light page. */
@Composable
internal fun rememberEpisodePageTint(seed: Int?): Color = rememberArtworkTint(
    seed = seed,
    background = UiColors.background,
    minContrast = if (LocalDarkTheme.current) 9f else 4.5f
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EpisodeTopBar(
    episode: PodcastEpisodeModel,
    tint: Color,
    showBackButton: Boolean,
    onBack: () -> Unit,
    moreMenu: @Composable () -> Unit
) {
    val context = LocalContext.current
    TopAppBar(
        expandedHeight = 56.dp,
        navigationIcon = {
            if (showBackButton) UiIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.common_action_back),
                onClick = onBack,
                tint = tint
            )
        },
        title = {
            Text(
                text = stringResource(R.string.view_podcast_settings_details),
                style = UiText.label.copy(fontSize = 18.sp, lineHeight = 24.sp),
                color = tint
            )
        },
        actions = {
            if (Features.FAVORITES) ContentFavoriteButton(contentId = episode.id, isPodcast = false, plain = true, tint = tint)
            UiIconButton(
                icon = Icons.Outlined.Share,
                contentDescription = stringResource(R.string.common_action_share),
                onClick = { shareEpisode(context, episode) },
                tint = tint
            )
            moreMenu()
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = UiColors.background,
            scrolledContainerColor = UiColors.background
        )
    )
}

private fun shareEpisode(context: Context, episode: PodcastEpisodeModel) {
    val link = episode.link.ifBlank { episode.audioUrl }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, episode.title)
        putExtra(Intent.EXTRA_TEXT, if (link.isBlank()) episode.title else "${episode.title}\n$link")
    }
    runCatching { context.startActivity(Intent.createChooser(intent, null)) }
}

/** The actions that Pocket Casts does not have on this page. */
@Composable
internal fun EpisodeMoreMenu(
    bundle: PodcastEpisodeBundle,
    tint: Color,
    devMode: Boolean,
    hasChapters: Boolean,
    onProcess: () -> Unit
) {
    val episode = bundle.episode
    val scope = rememberCoroutineScope()
    val db = LocalDatabase.current
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var showSaveToList by remember { mutableStateOf(false) }
    val isAlreadyDownloaded = bundle.download?.state ==
        app.hushpod.api.db.model.PodcastEpisodeDownloadState.DOWNLOADED.value
    val hasDesktopUrl = remember(context) {
        app.hushpod.automute.engine.HushCastPrefs.isWorkerActive(context)
    }

    if (showSaveToList) {
        app.hushpod.ui.dialog.bottomsheet.SaveToListBottomSheet(
            contentId = episode.id,
            isPodcast = false
        ) {
            showSaveToList = false
        }
    }
    Box {
        UiIconButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.episode_more_actions),
            onClick = { open = true },
            tint = tint
        )
        DropdownMenu(
            shape = expressiveMenuShape,
            expanded = open,
            onDismissRequest = { open = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.episode_save_to_playlist)) },
                onClick = {
                    open = false
                    showSaveToList = true
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.episode_process_again)) },
                onClick = {
                    open = false
                    onProcess()
                }
            )
            // Stage-specific variants, for testing only.
            if (devMode) {
                androidx.compose.material3.HorizontalDivider()
                if (!hasChapters) {
                    DropdownMenuItem(
                        text = { Text("Generate chapters (developer)") },
                        onClick = {
                            open = false
                            scope.launch {
                                val localFile = episode.craftDownloadFile(context)
                                val hasFile = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { localFile.exists() }
                                if (isAlreadyDownloaded && !hasDesktopUrl && hasFile) {
                                    app.hushpod.automute.worker.EpisodeAnalysisWorker.enqueueAnalyzeNow(
                                        context = context,
                                        episodeId = episode.id,
                                        audioPath = localFile.absolutePath,
                                        actionMode = app.hushpod.background.HushCastEngineBridge.defaultActionMode,
                                        episodeTitle = episode.title
                                    )
                                } else {
                                    app.hushpod.manager.DownloadManager.downloadEpisode(
                                        context = context,
                                        db = db,
                                        episodeId = episode.id,
                                        downloadMethod = if (hasDesktopUrl) {
                                            app.hushpod.automute.engine.DownloadAnalysisMethod.DESKTOP
                                        } else {
                                            app.hushpod.automute.engine.DownloadAnalysisMethod.ON_DEVICE
                                        },
                                        forceReprocess = isAlreadyDownloaded
                                    )
                                }
                            }
                        }
                    )
                }
                if (hasDesktopUrl) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (isAlreadyDownloaded) "Refresh on worker (developer)"
                                else "Download via worker (developer)"
                            )
                        },
                        onClick = {
                            open = false
                            scope.launch {
                                app.hushpod.manager.DownloadManager.downloadEpisode(
                                    context = context,
                                    db = db,
                                    episodeId = episode.id,
                                    downloadMethod = app.hushpod.automute.engine.DownloadAnalysisMethod.DESKTOP,
                                    forceReprocess = isAlreadyDownloaded
                                )
                            }
                        }
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isAlreadyDownloaded) "Re-download and analyze on phone (developer)"
                            else "Download and analyze on phone (developer)"
                        )
                    },
                    onClick = {
                        open = false
                        scope.launch {
                            app.hushpod.manager.DownloadManager.downloadEpisode(
                                context = context,
                                db = db,
                                episodeId = episode.id,
                                downloadMethod = app.hushpod.automute.engine.DownloadAnalysisMethod.ON_DEVICE
                            )
                        }
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (isAlreadyDownloaded) "Re-download audio only (developer)"
                            else "Download audio only (developer)"
                        )
                    },
                    onClick = {
                        open = false
                        scope.launch {
                            app.hushpod.manager.DownloadManager.downloadEpisode(
                                context = context,
                                db = db,
                                episodeId = episode.id,
                                downloadMethod = app.hushpod.automute.engine.DownloadAnalysisMethod.SKIP_ANALYSIS
                            )
                        }
                    }
                )
            }
        }
    }
}

/** The artwork, the title and the name of the podcast. */
@Composable
internal fun EpisodeHeader(
    episode: PodcastEpisodeModel,
    parent: PodcastModel?,
    tint: Color,
    onShowParent: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = UiSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(11.dp))
        ShimmerAsyncImage(
            modifier = Modifier
                .size(192.dp)
                .shadow(8.dp, UiRadius.control)
                .clip(UiRadius.control),
            model = episode.imageUrl ?: parent?.imageUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
        Spacer(Modifier.height(18.dp))
        SelectionContainer {
            Text(
                text = episode.title,
                style = UiText.pageTitle.copy(lineHeight = 33.sp),
                color = UiColors.foreground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() }
            )
        }
        val podcastName = parent?.fetchTitle() ?: episode.podcastTitle
        Row(
            modifier = Modifier
                .clip(UiRadius.control)
                .clickable(role = Role.Button, onClick = onShowParent)
                .heightIn(min = 40.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = podcastName,
                style = UiText.label.copy(fontSize = 18.sp, lineHeight = 24.sp),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** The play button on the line, with two actions on each side of it. */
@Composable
internal fun EpisodeActionRow(
    bundle: PodcastEpisodeBundle,
    tint: Color,
    onProcess: () -> Unit
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        UiSeparator(Modifier.padding(top = PlayButtonSize / 2))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = PlayButtonSize / 2 + 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            val action = Modifier.weight(1f)
            PodcastEpisodeDownloadButton(bundle = bundle, tint = tint, modifier = action)
            PodcastEpisodeProcessButton(bundle = bundle, tint = tint, onProcess = onProcess, modifier = action)
            Spacer(Modifier.weight(0.5f))
            PodcastEpisodeQueueButton(bundle = bundle, tint = tint, modifier = action)
            PodcastEpisodeMarkAsPlayedButton(bundle = bundle, tint = tint, modifier = action)
        }
        PodcastEpisodePlayButton(bundle = bundle, tint = tint, size = PlayButtonSize)
    }
    UiSeparator()
}

private val PlayButtonSize = 80.dp

@Composable
internal fun EpisodeDateLine(bundle: PodcastEpisodeBundle) {
    val episode = bundle.episode
    val style = UiText.rowSubtitle
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 22.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(formatEpisodeDate(episode.pubDate), style = style, color = UiColors.mutedForeground)
        if (episode.explicit) ExplicitBadge()
        Spacer(Modifier.weight(1f))
        val position = bundle.playState?.takeIf { !it.played }?.state ?: 0
        if (episode.duration > 0) Text(
            text = formatHoursMinutes(episode.duration - position).let {
                if (position > 0) stringResource(R.string.format_play_time_left, it) else it
            },
            style = style,
            color = UiColors.mutedForeground
        )
    }
}

@Composable
internal fun EpisodeTranscriptCard(tint: Color, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = UiRadius.control,
        color = UiColors.page,
        contentColor = UiColors.foreground
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(14.dp))
            Text(
                stringResource(R.string.episode_view_transcript),
                style = UiText.rowTitle,
                modifier = Modifier.weight(1f)
            )
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = UiColors.icon,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
internal fun EpisodeShowNotes(episode: PodcastEpisodeModel) {
    val notes = remember(episode.id, episode.description) {
        AnnotatedString.fromHtml(
            htmlString = showNotesHtml(episode.description),
            linkStyles = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
        ).let { it.subSequence(0, it.text.trimEnd().length) }
    }
    SelectionContainer {
        Text(
            text = notes,
            style = UiText.rowTitle.copy(fontSize = 18.sp, lineHeight = 29.sp, letterSpacing = 0.sp, lineHeightStyle = EvenLines),
            color = UiColors.foreground
        )
    }
}

/** Without this, the first and the last line of each paragraph are lower than the other lines. */
private val EvenLines = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private val HTML_BLOCK = Regex("<(p|br|ul|ol|div|h[1-6])[\\s/>]", RegexOption.IGNORE_CASE)

/** Plain text keeps its line breaks. In HTML they are only spaces, and more breaks would leave gaps. */
internal fun showNotesHtml(description: String): String =
    if (HTML_BLOCK.containsMatchIn(description)) description else description.replace("\n", "<br>")
