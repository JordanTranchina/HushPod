package app.hushpod.ui.dialog.bottomsheet.media

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.hushpod.automute.dsp.AdSkipEvent
import app.hushpod.automute.dsp.AdWindow
import app.hushpod.background.HushCastEngineBridge
import app.hushpod.ui.component.ui.UiColors
import app.hushpod.ui.component.ui.UiText

private sealed interface SubtitleState {
    data class Name(val text: String, val isChapter: Boolean) : SubtitleState
    data class Skipped(val event: AdSkipEvent) : SubtitleState
    data class InAd(val ad: AdWindow) : SubtitleState
}

/**
 * The one line under the episode title.  Almost always the current chapter, or the
 * podcast name if there are no chapters or the listener chose it with a tap on the artwork.  For a few seconds after an
 * automatic skip it says so and offers Undo; in an ad that isn't skipped by itself it offers Skip.
 * Its height is the same in each state, so the artwork and the seek bar never move.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlayerSubtitleSlot(
    podcastName: String,
    onOpenPodcast: (() -> Unit)?,
    /** The current chapter, or null to show the podcast name. */
    chapterName: String?,
    onOpenChapters: () -> Unit,
    adWindows: List<AdWindow>,
    activeUndo: AdSkipEvent?,
    positionMsState: State<Long>,
    onSkipAd: (AdWindow) -> Unit,
    onUndoSkip: (AdSkipEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val manualAd by remember(adWindows) {
        derivedStateOf {
            manualSkipAdAt(adWindows, positionMsState.value, HushCastEngineBridge.adSkipObserver)
        }
    }
    val ad = manualAd
    val state = when {
        activeUndo != null -> SubtitleState.Skipped(activeUndo)
        ad != null -> SubtitleState.InAd(ad)
        chapterName != null -> SubtitleState.Name(chapterName, isChapter = true)
        else -> SubtitleState.Name(podcastName, isChapter = false)
    }
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    AnimatedContent(
        targetState = state,
        transitionSpec = { fadeIn(effects) togetherWith fadeOut(effects) },
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        label = "playerSubtitle"
    ) { shown ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            when (shown) {
                is SubtitleState.Name -> Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable(enabled = shown.isChapter || onOpenPodcast != null) {
                            if (shown.isChapter) onOpenChapters() else onOpenPodcast?.invoke()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = shown.text,
                        style = UiText.label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                is SubtitleState.Skipped -> {
                    val savedMs = shown.event.jumpedToMs - shown.event.jumpedFromMs
                    AdMessage(
                        message = skippedMessage(formatAdDisplayLabel(shown.event.adWindow)),
                        time = formatSegmentMmSs(savedMs),
                        action = "Undo",
                        actionDescription = "Undo skip",
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        onAction = { onUndoSkip(shown.event) }
                    )
                }

                is SubtitleState.InAd -> {
                    // Whole seconds, so the line recomposes at most once a second.
                    val leftSec by remember(shown.ad) {
                        derivedStateOf { (shown.ad.endMs - positionMsState.value).coerceAtLeast(0L) / 1000L }
                    }
                    AdMessage(
                        message = formatAdDisplayLabel(shown.ad),
                        time = "${formatSegmentMmSs(leftSec * 1000L)} left",
                        action = "Skip",
                        actionDescription = "Skip sponsor",
                        icon = Icons.Rounded.SkipNext,
                        onAction = { onSkipAd(shown.ad) }
                    )
                }
            }
        }
    }
}

/** "Skipped ad", or the advertiser or segment name when the scan found one. */
internal fun skippedMessage(label: String): String =
    if (label == "Sponsor" || label == "Suggested Ad") "Skipped ad" else "Skipped $label"

@Composable
private fun AdMessage(
    message: String,
    time: String,
    action: String,
    actionDescription: String,
    icon: ImageVector,
    onAction: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Only the message is a live region: TalkBack must not read the time again each second.
        Text(
            text = message,
            style = UiText.label,
            color = MaterialTheme.colorScheme.tertiary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { liveRegion = LiveRegionMode.Polite }
        )
        Text(
            text = " · $time",
            style = UiText.label.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.tertiary,
            maxLines = 1
        )
        Spacer(Modifier.width(12.dp))
        // The button reserves a 48 dp touch target around its 32 dp shape.
        FilledTonalButton(
            onClick = onAction,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = UiColors.foreground.copy(alpha = 0.16f),
                contentColor = UiColors.foreground
            ),
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier = Modifier
                .height(32.dp)
                .semantics { contentDescription = actionDescription }
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(action, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/**
 * A tap on the artwork.  Not `clickable`: that consumes the press, and the swipe up for Up Next that
 * starts on the artwork would stop working.
 */
internal fun Modifier.tapToSwitchSubtitle(
    enabled: Boolean,
    label: String,
    onTap: () -> Unit
): Modifier = if (!enabled) this else composed {
    val currentOnTap by rememberUpdatedState(onTap)
    this
        .semantics {
            onClick(label = label) {
                currentOnTap()
                true
            }
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val up = waitForUpOrCancellation()
                if (up != null && (up.position - down.position).getDistance() < viewConfiguration.touchSlop) {
                    currentOnTap()
                }
            }
        }
}
