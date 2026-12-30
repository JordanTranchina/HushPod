package app.hushpod.automute.worker

/**
 * Decides whether an analysis may still post its notification.
 *
 * When the system stops a worker (charger removed, time limit), WorkManager removes the
 * notification at once, but the analysis runs on until its current speech window ends and then
 * reports progress. The stopped work is queued again, not finished, so WorkManager accepts that
 * late post and shows a notification that nothing updates or removes.
 */
internal class AnalysisNotificationGate(
    private val isStopped: () -> Boolean,
    private val clock: () -> Long
) {
    @Volatile
    private var lastPostMs: Long? = null

    inline fun post(block: () -> Unit) {
        if (isStopped()) return
        lastPostMs = clock()
        runCatching(block)
    }

    /**
     * How long the worker must wait before it ends. A post goes through the system to a service, so
     * one that is on its way when the worker ends would arrive after the removal and stay.
     */
    fun settleDelayMs(): Long {
        val last = lastPostMs ?: return 0L
        return (SETTLE_MS - (clock() - last)).coerceIn(0L, SETTLE_MS)
    }

    companion object {
        const val SETTLE_MS = 500L
    }
}
