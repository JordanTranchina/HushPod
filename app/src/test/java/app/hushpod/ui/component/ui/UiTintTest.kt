package app.hushpod.ui.component.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.hushpod.ui.component.model.episode.formatHoursMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiTintTest {
    private val darkPage = Color(0xFF1A1B1D)
    private val lightPage = Color(0xFFF7F9FA)

    @Test
    fun `a color that already stands out stays as it is`() {
        val red = Color(0xFFD9482B)
        assertEquals(red.toArgb(), artworkTint(red.toArgb(), darkPage).toArgb())
    }

    @Test
    fun `every artwork color is readable on both pages`() {
        val seeds = listOf(Color.Black, Color.White, darkPage, lightPage, Color(0xFF00001F), Color(0xFFFFF59D))
        for (page in listOf(darkPage, lightPage)) for (seed in seeds) {
            val tint = artworkTint(seed.toArgb(), page)
            assertTrue("$seed on $page", contrastRatio(tint, page) >= 3f)
        }
    }

    @Test
    fun `missing artwork colors are recognized`() {
        assertFalse(hasArtworkColor(null))
        assertFalse(hasArtworkColor(0))
        assertFalse(hasArtworkColor(-1))
        assertTrue(hasArtworkColor(0xFF145AAA.toInt()))
    }

    @Test
    fun `times are short`() {
        assertEquals("1m", formatHoursMinutes(0))
        assertEquals("40m", formatHoursMinutes(40 * 60))
        assertEquals("2h", formatHoursMinutes(2 * 3600))
        assertEquals("1h 4m", formatHoursMinutes(3600 + 4 * 60 + 30))
    }
}
