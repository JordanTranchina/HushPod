package app.hushpod

/**
 * Features of the original HushPod that this fork does not use.
 *
 * `false` removes a feature from every screen and stops its background work.  The code stays, so
 * that changes from the original app still merge, and so that a feature can come back with one
 * change here.  The values are not `const`, so the compiler does not report the unused code.
 */
object Features {
    /** Folders in the Podcasts list. */
    val FOLDERS: Boolean = false

    /** The star on an episode, the Favorites list and the favorites filter. */
    val FAVORITES: Boolean = false

    /**
     * Muting of words: the built-in filters, the user's word list and the mute sounds.  Speech to
     * text is not part of this: the ad search, the transcript and the chapters need it.
     */
    val WORD_MUTING: Boolean = false

    /** Scanner and its stations. */
    val SCANNER: Boolean = false

    /** Different ad settings for one podcast.  Settings for one episode stay. */
    val PODCAST_AD_SETTINGS: Boolean = false

    /** Processing on the user's own computer or server. */
    val OWN_WORKER: Boolean = false

    /** HushPod Cloud, the paid plan of the original developer. */
    val CLOUD: Boolean = false

    /** The sleep timer. */
    val SLEEP_TIMER: Boolean = false

    /** The AI summary of an episode. */
    val EPISODE_SUMMARY: Boolean = false

    /** Search by topic in the transcripts of all episodes.  Search in one transcript stays. */
    val TRANSCRIPT_TOPIC_SEARCH: Boolean = false

    /** A different name for a podcast. */
    val RENAME_PODCAST: Boolean = false

    /** Trailers and short clips of episodes. */
    val PREVIEWS: Boolean = false

    /** The choice of a country for the trending podcasts. */
    val DISCOVER_COUNTRY: Boolean = false

    /** Notifications for new episodes. */
    val NEW_EPISODE_NOTIFICATIONS: Boolean = false

    /** Two-pane screens for tablets and foldables.  The landscape layout of a phone stays. */
    val TWO_PANE: Boolean = false

    /** Dark styles other than the standard one. */
    val DARK_STYLES: Boolean = false
}
