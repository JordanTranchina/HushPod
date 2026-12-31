package app.hushpod.ui.view.model

import app.hushpod.ui.formatEpisodeDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.util.Locale

class EpisodePageTextTest {

    @Test
    fun plainTextKeepsItsLineBreaks() {
        assertEquals("One<br>Two", showNotesHtml("One\nTwo"))
        assertEquals("<a href=\"x\">One</a><br>Two", showNotesHtml("<a href=\"x\">One</a>\nTwo"))
    }

    @Test
    fun htmlGetsNoMoreLineBreaks() {
        val html = "<p>One</p>\n<ul>\n<li>Two</li>\n</ul>"
        assertEquals(html, showNotesHtml(html))
        assertEquals("One<br/>\nTwo", showNotesHtml("One<br/>\nTwo"))
    }

    @Test
    fun dateIsWrittenInFull() {
        val zone = ZoneId.of("UTC")
        assertEquals("December 30, 2026", formatEpisodeDate(1798588800L + 43200L, zone, Locale.US))
        assertEquals("30. Dezember 2026", formatEpisodeDate(1798588800L + 43200L, zone, Locale.GERMANY))
    }
}
