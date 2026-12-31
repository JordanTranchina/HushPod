package app.hushpod.ui.navigation

import app.hushpod.CarTabKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class NavBarItemsTest {

    @Test
    fun `the default tabs follow Pocket Casts, with Processing in the middle`() {
        assertEquals(
            listOf("Podcasts", "Playlists", "Processing", "Discover", "Up Next", "Profile"),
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
        assertEquals("HOME,PROCESSING,UP_NEXT,PROFILE", NavBarItems.withProcessingTab("HOME,UP_NEXT,PROFILE"))
        assertEquals("HOME,PROCESSING,DISCOVER", NavBarItems.withProcessingTab("HOME, DISCOVER"))
        assertEquals("HOME,PROCESSING,PROFILE", NavBarItems.withProcessingTab("HOME,PROCESSING,PROFILE"))
        val full = "HOME,LIBRARY,DISCOVER,UP_NEXT,DOWNLOADS,PROFILE"
        assertEquals(full, NavBarItems.withProcessingTab(full))
    }

    @Test
    fun `Processing moves to the middle, and the other tabs keep their order`() {
        assertEquals(
            "HOME,LIBRARY,PROCESSING,UP_NEXT,PROFILE",
            NavBarItems.processingInMiddle("HOME,LIBRARY,UP_NEXT,PROCESSING,PROFILE")
        )
        assertEquals(
            NavBarItems.DEFAULT_RAW,
            NavBarItems.processingInMiddle("HOME,LIBRARY,DISCOVER,UP_NEXT,PROCESSING,PROFILE")
        )
        val removed = "HOME,LIBRARY,DISCOVER,UP_NEXT,PROFILE"
        assertEquals(removed, NavBarItems.processingInMiddle(removed))
    }

    @Test
    fun `the car opens on Podcasts by default`() {
        assertEquals(CarTabKeys.PODCASTS, CarTabKeys.DEFAULT.first())
    }
}
