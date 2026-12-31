package app.hushpod.ui.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
class PaneDirectiveTest {
    private val twoPanes = PaneScaffoldDirective(
        maxHorizontalPartitions = 2,
        horizontalPartitionSpacerSize = 24.dp,
        maxVerticalPartitions = 1,
        verticalPartitionSpacerSize = 0.dp,
        defaultPanePreferredWidth = 360.dp,
        excludedBounds = emptyList()
    )

    @Test
    fun phoneInLandscapeHasOnePane() {
        // 918 x 411 dp: the window class of a large phone on its side.
        val directive = twoPanes.forWindowHeight(WindowSizeClass(minWidthDp = 840, minHeightDp = 0))
        assertEquals(1, directive.maxHorizontalPartitions)
        assertEquals(0.dp, directive.horizontalPartitionSpacerSize)
    }

    @Test
    fun tabletKeepsTwoPanes() {
        val directive = twoPanes.forWindowHeight(WindowSizeClass(minWidthDp = 840, minHeightDp = 480))
        assertEquals(2, directive.maxHorizontalPartitions)
    }
}
