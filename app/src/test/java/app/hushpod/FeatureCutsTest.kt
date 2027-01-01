package app.hushpod

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureCutsTest {

    @Test
    fun `podcasts of a folder take the place of the folder`() {
        val state = PodcastGridState(
            folders = listOf(PodcastFolder(id = "f", name = "News", colorIndex = 0, origins = listOf("b", "c"))),
            customOrder = listOf("podcast:a", "folder:f", "podcast:d")
        )
        val result = PodcastGridOrganization.withoutFolders(state)
        assertTrue(result.folders.isEmpty())
        assertEquals(listOf("podcast:a", "podcast:b", "podcast:c", "podcast:d"), result.customOrder)
    }

    @Test
    fun `an order without folders does not change`() {
        val state = PodcastGridState(customOrder = listOf("podcast:a", "podcast:b"))
        assertSame(state, PodcastGridOrganization.withoutFolders(state))
    }

    @Test
    fun `the player does not offer the sleep timer or favorites`() {
        assertFalse(PlayerToolbarAction.SLEEP.isOffered)
        assertFalse(PlayerToolbarAction.FAVORITE.isOffered)
        assertTrue(PlayerToolbarAction.SPEED.isOffered)
    }
}
