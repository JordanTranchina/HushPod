package app.hushpod.automute.dsp

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessorChain
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi

/**
 * Media3's DefaultAudioProcessorChain, plus Sample-Drop Micro-Skip and one silence processor for
 * each [TrimSilenceLevel]. The settings of a silence processor are fixed when it is created, so a
 * change of level turns on a different processor. At most one is on at a time.
 */
@OptIn(UnstableApi::class)
class HushCastAudioProcessorChain(
    private val autoMuteAudioProcessor: AutoMuteAudioProcessor,
    private val sonicAudioProcessor: SonicAudioProcessor = SonicAudioProcessor()
) : AudioProcessorChain {

    private val silenceProcessors = TrimSilenceLevel.entries
        .filter { it != TrimSilenceLevel.OFF }
        .associateWith { it.createProcessor() }

    private val processors: Array<AudioProcessor> =
        arrayOf(autoMuteAudioProcessor, *silenceProcessors.values.toTypedArray(), sonicAudioProcessor)

    /** Takes effect the next time the player applies its skip-silence setting. */
    @Volatile
    var trimSilenceLevel: TrimSilenceLevel = TrimSilenceLevel.OFF

    override fun getAudioProcessors(): Array<AudioProcessor> = processors

    override fun applyPlaybackParameters(playbackParameters: PlaybackParameters): PlaybackParameters {
        sonicAudioProcessor.setSpeed(playbackParameters.speed)
        sonicAudioProcessor.setPitch(playbackParameters.pitch)
        return playbackParameters
    }

    override fun applySkipSilenceEnabled(skipSilenceEnabled: Boolean): Boolean {
        val level = trimSilenceLevel
        silenceProcessors.forEach { (key, processor) ->
            processor.setEnabled(skipSilenceEnabled && key == level)
        }
        return skipSilenceEnabled
    }

    override fun getMediaDuration(playoutDuration: Long): Long =
        if (sonicAudioProcessor.isActive) sonicAudioProcessor.getMediaDuration(playoutDuration) else playoutDuration

    /** Every flush sets the count of each processor to zero, so only the active one adds to the sum. */
    override fun getSkippedOutputFrameCount(): Long =
        silenceProcessors.values.sumOf { it.skippedFrames } + autoMuteAudioProcessor.skippedFrames
}
