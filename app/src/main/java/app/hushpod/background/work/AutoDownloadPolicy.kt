package app.hushpod.background.work

/** Decides which newly found episodes HushPod downloads (and then scans) by itself. */
object AutoDownloadPolicy {

    /**
     * The most episodes of one podcast that one refresh downloads. A feed that gives its whole
     * archive new ids would otherwise queue every old episode.
     */
    const val MAX_PER_REFRESH = 10

    /**
     * With "all podcasts" on, every followed podcast is included, also those followed later, except
     * the ones turned off in their own settings. With it off, only the podcast's own switch counts.
     */
    fun isEnabled(
        origin: String,
        allPodcasts: Boolean,
        excludedOrigins: Set<String>,
        podcastSwitch: Boolean
    ): Boolean = if (allPodcasts) origin !in excludedOrigins else podcastSwitch

    /** The newest [MAX_PER_REFRESH] of the episodes a refresh found. */
    fun <T> pick(newEpisodes: List<T>, pubDate: (T) -> Long): List<T> =
        newEpisodes.sortedByDescending(pubDate).take(MAX_PER_REFRESH)
}
