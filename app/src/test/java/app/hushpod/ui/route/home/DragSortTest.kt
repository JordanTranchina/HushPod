package app.hushpod.ui.route.home

import org.junit.Assert.assertEquals
import org.junit.Test

class DragSortTest {
    private val keys = listOf("a", "b", "c", "d")

    @Test
    fun `move puts the key at the new position and clamps`() {
        assertEquals(listOf("b", "c", "a", "d"), DragSort.move(keys, "a", 2))
        assertEquals(listOf("d", "a", "b", "c"), DragSort.move(keys, "d", -3))
        assertEquals(listOf("b", "c", "d", "a"), DragSort.move(keys, "a", 99))
        assertEquals(keys, DragSort.move(keys, "b", 1))
        assertEquals(keys, DragSort.move(keys, "x", 1))
    }

    @Test
    fun `merge keeps the dragged order and adds or drops podcasts that changed`() {
        assertEquals(keys, DragSort.merge(keys, null))
        assertEquals(listOf("c", "a", "b", "d"), DragSort.merge(keys, listOf("c", "gone", "a")))
    }
}
