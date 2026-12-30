package app.hushpod.ui.navigation

import app.hushpod.CarTabKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class NavBarItemsTest {

    @Test
    fun `the default tabs follow Pocket Casts, with Processing before Profile`() {
        assertEquals(
            listOf("Podcasts", "Playlists", "Discover", "Up Next", "Processing", "Profile"),
            NavBarItems.parseList(NavBarItems.DEFAULT_RAW).map { it.displayTitle }
        )
    }

    @Test
    fun `tabs saved by an older version still load`() {
        assertEquals(
            listOf(NavBarItems.HOME, NavBarItems.DISCOVER, NavBarItems.LIBRARY),
            NavBarItems.parseList("HOME,DISCOVER,LIBRARY")
        )
    }

    @Test
    fun `a bar from an older version gets the Processing tab when it has space`() {
        assertEquals("HOME,UP_NEXT,PROCESSING,PROFILE", NavBarItems.withProcessingTab("HOME,UP_NEXT,PROFILE"))
        assertEquals("HOME,DISCOVER,PROCESSING", NavBarItems.withProcessingTab("HOME, DISCOVER"))
        assertEquals("HOME,PROCESSING,PROFILE", NavBarItems.withProcessingTab("HOME,PROCESSING,PROFILE"))
        val full = "HOME,LIBRARY,DISCOVER,UP_NEXT,DOWNLOADS,PROFILE"
        assertEquals(full, NavBarItems.withProcessingTab(full))
    }

    @Test
    fun `the car opens on Podcasts by default`() {
        assertEquals(CarTabKeys.PODCASTS, CarTabKeys.DEFAULT.first())
    }
}
