package app.hushpod.automute.dsp

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessingPipeline
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.util.UnstableApi
import com.google.common.collect.ImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
class TrimSilenceLevelTest {

    private val sampleRate = 44_100
    private val chain = HushCastAudioProcessorChain(AutoMuteAudioProcessor())
    private val pipeline = AudioProcessingPipeline(ImmutableList.copyOf(chain.audioProcessors))

    /** Applies a level in the same order as DefaultAudioSink: chain first, then a pipeline flush. */
    private fun apply(level: TrimSilenceLevel) {
        chain.trimSilenceLevel = level
        chain.applySkipSilenceEnabled(level != TrimSilenceLevel.OFF)
        pipeline.configure(AudioFormat(sampleRate, 2, C.ENCODING_PCM_16BIT))
        pipeline.flush(StreamMetadata.DEFAULT)
    }

    /** Plays 1 s of tone, a pause, and 1 s of tone; returns the length of the output in ms. */
    private fun play(pauseMs: Int): Long {
        val frames = sampleRate * (2_000 + pauseMs) / 1_000
        val pause = sampleRate until (frames - sampleRate)
        val input = ByteBuffer.allocateDirect(frames * 4).order(ByteOrder.nativeOrder())
        repeat(frames) { i ->
            val sample: Short = if (i in pause) 0 else if (i % 2 == 0) 8_000 else -8_000
            input.putShort(sample).putShort(sample)
        }
        input.flip()
        var bytes = 0L
        fun drain() {
            while (true) {
                val out = pipeline.output
                if (!out.hasRemaining()) return
                bytes += out.remaining()
                out.position(out.limit())
            }
        }
        val end = input.limit()
        while (input.position() < end) {
            input.limit(minOf(input.position() + 8_192, end))
            while (input.hasRemaining()) {
                pipeline.queueInput(input)
                drain()
            }
            input.limit(end)
        }
        pipeline.queueEndOfStream()
        while (!pipeline.isEnded) drain()
        val outputFrames = bytes / 4
        // The player adds this count to its position, so it must match what was removed.
        assertEquals(frames.toLong(), outputFrames + chain.skippedOutputFrameCount)
        return outputFrames * 1_000 / sampleRate
    }

    private fun pauseAfterTrim(level: TrimSilenceLevel, pauseMs: Int): Long {
        apply(level)
        return play(pauseMs) - 2_000
    }

    @Test
    fun `each level keeps the expected part of a one second pause`() {
        val expected = mapOf(
            TrimSilenceLevel.OFF to 1_000L,
            TrimSilenceLevel.LOW to 750L,
            TrimSilenceLevel.MEDIUM to 475L,
            TrimSilenceLevel.HIGH to 280L,
            TrimSilenceLevel.MAD_MAX to 50L
        )
        expected.forEach { (level, keptMs) ->
            val actual = pauseAfterTrim(level, 1_000)
            assertTrue("$level kept $actual ms, expected $keptMs ms", actual in keptMs - 5..keptMs + 5)
        }
    }

    @Test
    fun `a stronger level never keeps more of a pause`() {
        for (pauseMs in listOf(40, 80, 200, 400, 700, 3_000, 15_000)) {
            val kept = TrimSilenceLevel.entries.map { pauseAfterTrim(it, pauseMs) }
            assertEquals("pause of $pauseMs ms: $kept", kept.sortedDescending(), kept)
        }
    }

    @Test
    fun `trim silence can be turned off again`() {
        pauseAfterTrim(TrimSilenceLevel.MAD_MAX, 1_000)
        assertEquals(1_000L, pauseAfterTrim(TrimSilenceLevel.OFF, 1_000))
        assertEquals(0L, chain.skippedOutputFrameCount)
    }

    @Test
    fun `the old switch becomes High and a saved level wins`() {
        assertEquals(TrimSilenceLevel.OFF, TrimSilenceLevel.fromSaved(null, null))
        assertEquals(TrimSilenceLevel.OFF, TrimSilenceLevel.fromSaved(null, false))
        assertEquals(TrimSilenceLevel.HIGH, TrimSilenceLevel.fromSaved(null, true))
        assertEquals(TrimSilenceLevel.OFF, TrimSilenceLevel.fromSaved("OFF", true))
        assertEquals(TrimSilenceLevel.MAD_MAX, TrimSilenceLevel.fromSaved("MAD_MAX", false))
        assertEquals(TrimSilenceLevel.OFF, TrimSilenceLevel.fromSaved("unknown", null))
    }
}
