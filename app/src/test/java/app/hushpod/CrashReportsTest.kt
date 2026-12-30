package app.hushpod

import io.sentry.Breadcrumb
import io.sentry.SentryEvent
import io.sentry.protocol.Message
import io.sentry.protocol.SentryException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class CrashReportsTest {
    @Test
    fun `private feed links are removed`() {
        assertEquals(
            "Bad feed \"[url]\" (404)",
            CrashReports.scrub("Bad feed \"https://feeds.example.com/private/abc123?auth=s3cret\" (404)")
        )
        assertEquals("u=[url]", CrashReports.scrub("u=https%3A%2F%2Fexample.com%2Frss%3Ftoken%3Dabc"))
        assertEquals("GET [url] failed", CrashReports.scrub("GET example.com/rss?token=abc failed"))
        assertEquals("login [email]", CrashReports.scrub("login person@example.com"))
    }

    @Test
    fun `quoted server data is removed`() {
        assertEquals(
            "Unexpected token\nJSON input: [removed]",
            CrashReports.scrub("Unexpected token\nJSON input: {\"feed\":\n\"secret\"}")
        )
    }

    @Test
    fun `ordinary error text stays the same`() {
        val text = "Player is accessed on the wrong thread. Current thread: 'DefaultDispatcher-worker-1' (is it null?)"
        assertEquals(text, CrashReports.scrub(text))
    }

    @Test
    fun `an event is cleaned in all its text`() {
        val secret = "https://example.com/rss?token=abc"
        val event = SentryEvent().apply {
            message = Message().apply { message = secret; formatted = secret; params = listOf(secret) }
            exceptions = listOf(secret, "caused by $secret").map { SentryException().apply { value = it } }
            breadcrumbs = listOf(Breadcrumb(secret))
        }
        val clean = CrashReports.clean(event)
        assertEquals("[url]", clean.message?.message)
        assertEquals("[url]", clean.message?.formatted)
        assertNull(clean.message?.params)
        assertNull(clean.breadcrumbs)
        assertFalse(clean.exceptions.orEmpty().any { "token" in it.value.orEmpty() })
    }
}
