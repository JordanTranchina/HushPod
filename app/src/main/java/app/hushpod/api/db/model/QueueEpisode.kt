package app.hushpod.api.db.model

/** The part of an episode that a row of Up Next shows. */
data class QueueEpisode(
    val id: String,
    val title: String,
    val imageUrl: String?,
    val pubDate: Long,
    /** In seconds, 0 or less when the feed doesn't give it. */
    val duration: Int,
    /** The position in seconds. */
    val progress: Int,
    val played: Boolean,
    val downloadState: Int
) {
    val isDownloaded: Boolean
        get() = downloadState == PodcastEpisodeDownloadState.DOWNLOADED.value

    val secondsLeft: Int
        get() = if (duration <= 0) 0 else (duration - progress).coerceAtLeast(0)
}
