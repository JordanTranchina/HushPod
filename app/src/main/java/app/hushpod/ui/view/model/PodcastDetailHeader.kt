package app.hushpod.ui.view.model

import app.hushpod.Features
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.hushpod.R
import app.hushpod.api.db.model.PodcastModel
import app.hushpod.api.db.model.PodcastSubscriptionModel
import app.hushpod.ui.component.model.ContentFavoriteButton
import app.hushpod.ui.component.model.podcast.ExplicitBadge
import app.hushpod.ui.component.model.podcast.PodcastTrailerButton
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiIconButton
import app.hushpod.ui.component.ui.UiIconButtonVariant
import app.hushpod.ui.component.ui.UiSeparator
import app.hushpod.ui.component.ui.UiSpacing
import app.hushpod.ui.component.ui.UiText

/** The show's name. A tap opens its author and description below it. */
@Composable
internal fun PodcastTitleBlock(podcast: PodcastModel) {
    var expanded by rememberSaveable(podcast.origin) { mutableStateOf(false) }
    val turn by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "descriptionChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(UiColors.page)
            .padding(horizontal = UiSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(
                        if (expanded) R.string.podcast_hide_description else R.string.podcast_show_description
                    )
                ) { expanded = !expanded }
                .heightIn(min = 48.dp)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // As wide as the chevron, so the name stays in the middle.
            Spacer(Modifier.width(28.dp))
            Text(
                text = podcast.fetchTitle(),
                style = UiText.pageTitle,
                color = UiColors.foreground,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .semantics { heading() }
            )
            Icon(
                Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = UiColors.icon,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(24.dp)
                    .graphicsLayer { rotationZ = turn }
            )
        }

        val showTrailer = Features.PREVIEWS && podcast.trailerUrl.isNotBlank()
        if (podcast.explicit || showTrailer) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (podcast.explicit) ExplicitBadge()
                if (showTrailer) PodcastTrailerButton(podcast = podcast)
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (podcast.author.isNotBlank()) Text(
                    text = podcast.author,
                    style = UiText.label,
                    color = UiColors.foreground
                )
                val description = remember(podcast.description) {
                    AnnotatedString.fromHtml(podcast.description.replace("\n", "<br>"))
                }
                SelectionContainer {
                    Text(
                        text = description,
                        style = UiText.rowSubtitle,
                        color = UiColors.mutedForeground
                    )
                }
            }
        }
    }
}

/** Subscribe, folder, notifications, settings and favorite. */
@Composable
internal fun PodcastActionRow(
    podcast: PodcastModel,
    subscription: PodcastSubscriptionModel?,
    onSubscribe: () -> Unit,
    onUnsubscribe: () -> Unit,
    onMoveToFolder: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(UiColors.page)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val subscribed = subscription != null
        IconButton(
            modifier = Modifier.size(48.dp),
            onClick = if (subscribed) onUnsubscribe else onSubscribe
        ) {
            Icon(
                imageVector = if (subscribed) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                contentDescription = stringResource(
                    if (subscribed) R.string.common_action_unsubscribe else R.string.common_action_subscribe
                ),
                tint = if (subscribed) UiColors.success else UiColors.accent,
                modifier = Modifier.size(26.dp)
            )
        }
        if (subscription != null) {
            if (Features.FOLDERS) UiIconButton(
                icon = Icons.Outlined.CreateNewFolder,
                contentDescription = "Move to folder",
                onClick = onMoveToFolder,
                variant = UiIconButtonVariant.Muted
            )
            val notify = subscription.enableNotifications
            if (Features.NEW_EPISODE_NOTIFICATIONS) IconButton(
                modifier = Modifier.size(48.dp),
                onClick = { onToggleNotifications(!notify) }
            ) {
                Icon(
                    imageVector = if (notify) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = stringResource(
                        if (notify) R.string.podcast_notifications_off else R.string.podcast_notifications_on
                    ),
                    tint = if (notify) UiColors.accent else UiColors.icon,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        UiIconButton(
            icon = Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.route_podcast_settings),
            onClick = onOpenSettings,
            variant = UiIconButtonVariant.Muted
        )
        if (Features.FAVORITES) ContentFavoriteButton(contentId = podcast.origin, isPodcast = true, plain = true)
    }
}

/** The number of episodes, with the switch that hides or shows the played ones. */
@Composable
internal fun PodcastEpisodeInfoBar(
    episodeCount: Int?,
    playedHidden: Boolean,
    tint: Color,
    onTogglePlayed: () -> Unit
) {
    Column(Modifier.background(UiColors.page)) {
        UiSeparator()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(start = UiSpacing.screen, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = episodeCount?.let { pluralStringResource(R.plurals.episode_count, it, it) }.orEmpty(),
                style = UiText.rowSubtitle,
                color = UiColors.mutedForeground,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onTogglePlayed) {
                Text(
                    text = stringResource(
                        if (playedHidden) R.string.podcast_show_played else R.string.podcast_hide_played
                    ),
                    style = UiText.rowSubtitle,
                    color = tint
                )
            }
        }
        UiSeparator()
    }
}
