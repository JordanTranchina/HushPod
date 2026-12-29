package app.hushpod.ui.dialog.bottomsheet.media

import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeepPlayerScreenOnTest {
    @Test
    fun staysOnWhilePlaying() {
        assertTrue(shouldKeepPlayerScreenOn(true, isPlaying = true, playWhenReady = true, Player.STATE_READY))
    }

    @Test
    fun staysOnWhileLoadingAudioThatWillPlay() {
        assertTrue(shouldKeepPlayerScreenOn(true, isPlaying = false, playWhenReady = true, Player.STATE_BUFFERING))
    }

    @Test
    fun turnsOffNormallyWhenPausedOrEnded() {
        assertFalse(shouldKeepPlayerScreenOn(true, isPlaying = false, playWhenReady = false, Player.STATE_READY))
        assertFalse(shouldKeepPlayerScreenOn(true, isPlaying = false, playWhenReady = false, Player.STATE_BUFFERING))
        assertFalse(shouldKeepPlayerScreenOn(true, isPlaying = false, playWhenReady = true, Player.STATE_ENDED))
    }

    @Test
    fun turnsOffNormallyWhenSettingIsOff() {
        assertFalse(shouldKeepPlayerScreenOn(false, isPlaying = true, playWhenReady = true, Player.STATE_READY))
    }
}
