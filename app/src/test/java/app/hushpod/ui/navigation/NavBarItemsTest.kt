package app.hushpod.ui.navigation

import app.hushpod.CarTabKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class NavBarItemsTest {

    @Test
    fun `the default tabs follow Pocket Casts`() {
        assertEquals(
            listOf("Podcasts", "Playlists", "Discover", "Up Next", "Profile"),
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
    fun `the car opens on Podcasts by default`() {
        assertEquals(CarTabKeys.PODCASTS, CarTabKeys.DEFAULT.first())
    }
}
