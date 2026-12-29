package app.hushpod.automute.dsp

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor

/**
 * How strongly pauses are shortened.
 *
 * A pause shorter than [minimumPauseUs] plays in full. A longer pause keeps [minimumPauseUs], plus
 * [keepRatio] of the time above it, up to [maximumPauseUs] in total.
 */
enum class TrimSilenceLevel(
    val label: String,
    val description: String,
    internal val minimumPauseUs: Long,
    internal val keepRatio: Float,
    internal val maximumPauseUs: Long
) {
    OFF("Off", "Pauses play at full length", 0L, 1f, 0L),
    LOW("Low", "Shortens only long pauses", 500_000L, 0.5f, 3_000_000L),
    MEDIUM("Medium", "Shortens most pauses", 250_000L, 0.3f, 2_500_000L),

    /** The Media3 default values, which the on/off switch before the levels also used. */
    HIGH("High", "Shortens short and long pauses", 100_000L, 0.2f, 2_000_000L),
    MAD_MAX("Mad Max", "Removes almost all silence", 50_000L, 0f, 50_000L);

    @OptIn(UnstableApi::class)
    internal fun createProcessor() = SilenceSkippingAudioProcessor(
        minimumPauseUs,
        keepRatio,
        maximumPauseUs,
        SilenceSkippingAudioProcessor.DEFAULT_MIN_VOLUME_TO_KEEP_PERCENTAGE,
        SilenceSkippingAudioProcessor.DEFAULT_SILENCE_THRESHOLD_LEVEL
    )

    companion object {
        /**
         * The saved level. Before the levels there was one on/off switch ([legacyEnabled]); "on"
         * becomes [HIGH], which sounds the same.
         */
        fun fromSaved(name: String?, legacyEnabled: Boolean?): TrimSilenceLevel =
            entries.firstOrNull { it.name == name }
                ?: if (legacyEnabled == true) HIGH else OFF
    }
}
