package app.hushpod

import android.content.Context
import androidx.core.content.edit
import io.sentry.Sentry
import io.sentry.SentryEvent
import io.sentry.SentryOptions
import io.sentry.android.core.SentryAndroid

/**
 * Sends crashes, native crashes and "app not responding" events to the Sentry project of this fork.
 *
 * Only builds with a [BuildConfig.SENTRY_DSN] report. Nothing else is collected: no usage data, no
 * breadcrumbs, no screenshots. Feed links can hold a private access token, so [scrub] removes web
 * addresses from the text of every report before it leaves the phone.
 */
object CrashReports {
    // SharedPreferences, not DataStore: the value is needed before the rest of the app starts.
    private const val PREFS = "crash_reports"
    private const val KEY_ENABLED = "enabled"

    val available: Boolean get() = BuildConfig.SENTRY_DSN.isNotBlank()

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putBoolean(KEY_ENABLED, enabled) }
        if (enabled) start(context) else Sentry.close()
    }

    fun start(context: Context) {
        if (!available || !isEnabled(context)) return
        // Crash reports must never be the reason that the app does not start.
        runCatching {
            SentryAndroid.init(context.applicationContext) { options ->
                options.dsn = BuildConfig.SENTRY_DSN
                options.release = "${BuildConfig.APPLICATION_ID}@${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"
                options.environment = BuildConfig.BUILD_TYPE
                options.isTombstoneEnabled = true
                options.isSendDefaultPii = false
                options.isEnableAutoSessionTracking = false
                options.isSendClientReports = false
                options.enableAllAutoBreadcrumbs(false)
                options.beforeSend = SentryOptions.BeforeSendCallback { event, _ -> clean(event) }
            }
        }
    }

    internal fun clean(event: SentryEvent): SentryEvent {
        event.breadcrumbs = null
        event.request = null
        event.serverName = null
        event.message?.let {
            it.message = it.message?.let(::scrub)
            it.formatted = it.formatted?.let(::scrub)
            it.params = null
        }
        event.exceptions?.forEach { it.value = it.value?.let(::scrub) }
        return event
    }

    private val jsonInput = Regex("""JSON input:.*""", RegexOption.DOT_MATCHES_ALL)
    private val url = Regex("""[a-z][a-z0-9+.-]*(?:://|%3A%2F%2F)[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val query = Regex("""[^\s"'<>]*\?[^\s"'<>]*=[^\s"'<>]*""")
    private val email = Regex("""[^\s"'<>/]+@[^\s"'<>/]+\.[a-z]{2,}""", RegexOption.IGNORE_CASE)
    private const val MAX_LENGTH = 2000

    /** Removes web addresses, query strings, email addresses and quoted server data from [text]. */
    internal fun scrub(text: String): String = text
        .replace(jsonInput, "JSON input: [removed]")
        .replace(url, "[url]")
        .replace(query, "[url]")
        .replace(email, "[email]")
        .take(MAX_LENGTH)
}
