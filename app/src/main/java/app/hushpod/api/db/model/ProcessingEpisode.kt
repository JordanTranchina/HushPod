package app.hushpod.api.db.model

/** What the Processing tab shows of an episode, without the long columns such as the description. */
data class ProcessingEpisode(
    val id: String,
    val title: String,
    val origin: String,
    val podcastTitle: String,
    val imageUrl: String?,
    /** In seconds. */
    val pubDate: Long
)
