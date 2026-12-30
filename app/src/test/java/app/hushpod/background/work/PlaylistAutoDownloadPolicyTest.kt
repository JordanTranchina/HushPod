package app.hushpod.background.work

import app.hushpod.api.db.dao.PlaylistDownloadCandidate
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistAutoDownloadPolicyTest {

    private fun episodes(listId: Int, vararg ids: String, downloaded: Set<String> = emptySet()) =
        ids.map { PlaylistDownloadCandidate(listId, it, it in downloaded) }

    @Test
    fun `takes the first episodes of each playlist up to its own limit`() {
        val plan = PlaylistAutoDownloadPolicy.plan(
            unplayed = episodes(1, "a", "b", "c") + episodes(2, "d", "e"),
            limits = mapOf(1 to 2, 2 to 1),
            handled = emptySet()
        )
        assertEquals(listOf("a", "b", "d"), plan.downloads)
    }

    @Test
    fun `a downloaded episode counts toward the limit`() {
        val plan = PlaylistAutoDownloadPolicy.plan(
            episodes(1, "a", "b", "c", downloaded = setOf("a")), mapOf(1 to 2), emptySet()
        )
        assertEquals(listOf("b"), plan.downloads)
    }

    @Test
    fun `a deleted download does not come back`() {
        val first = PlaylistAutoDownloadPolicy.plan(
            episodes(1, "a", "b", downloaded = setOf("a", "b")), mapOf(1 to 5), emptySet()
        )
        val afterDelete = PlaylistAutoDownloadPolicy.plan(
            episodes(1, "a", "b", downloaded = setOf("b")), mapOf(1 to 5), first.handled
        )
        assertEquals(emptyList<String>(), afterDelete.downloads)
    }

    @Test
    fun `playing an episode brings in the next one`() {
        val first = PlaylistAutoDownloadPolicy.plan(episodes(1, "a", "b", "c"), mapOf(1 to 2), emptySet())
        val next = PlaylistAutoDownloadPolicy.plan(
            episodes(1, "b", "c", downloaded = setOf("b")), mapOf(1 to 2), first.handled
        )
        assertEquals(listOf("c"), next.downloads)
        assertEquals(setOf("1:b", "1:c"), next.handled)
    }

    @Test
    fun `an episode in two playlists downloads once`() {
        val plan = PlaylistAutoDownloadPolicy.plan(
            episodes(1, "a") + episodes(2, "a"), mapOf(1 to 5, 2 to 5), emptySet()
        )
        assertEquals(listOf("a"), plan.downloads)
    }
}
