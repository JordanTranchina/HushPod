package app.hushpod.ui.component.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Icons that Material doesn't have in the shape the design needs. Drawn for this app. */
object UiIcons {

    /** The Podcasts tab: a 3 by 3 grid. */
    val Grid: ImageVector by lazy {
        icon("Grid") {
            for (x in listOf(3f, 9.5f, 16f)) for (y in listOf(3f, 9.5f, 16f)) {
                fill("M${x + 1},${y}h3a1,1 0 0 1 1,1v3a1,1 0 0 1 -1,1h-3a1,1 0 0 1 -1,-1v-3a1,1 0 0 1 1,-1z")
            }
        }
    }

    /** Up Next: a play mark in front of a list. */
    val UpNext: ImageVector by lazy {
        icon("UpNext", autoMirror = true) {
            fill("M2.5,3v8l6.5,-4z")
            stroke("M12,7h9M9,12.5h12M9,18h12")
        }
    }

    /** Clear Up Next: a cross in front of a list. */
    val ClearUpNext: ImageVector by lazy {
        icon("ClearUpNext", autoMirror = true) {
            stroke("M2.5,3.5l5.5,5.5M8,3.5l-5.5,5.5")
            stroke("M12,7h9M9,12.5h12M9,18h12", alpha = 0.5f)
        }
    }

    /** Downloaded: a check mark on a line. */
    val Downloaded: ImageVector by lazy {
        icon("Downloaded") { stroke("M6.5,8.5l4.5,4.5l8,-8.5M4,19h16", width = 2.5f) }
    }

    /** Processed: a sound wave on the same line as [Downloaded]. */
    val Processed: ImageVector by lazy {
        icon("Processed") { stroke("M4,8v3M8,5v9M12,3v13M16,6v7M20,8v3M4,20h16", width = 2.2f) }
    }

    val DragHandle: ImageVector by lazy {
        icon("DragHandle") { stroke("M2,6.5h20M2,12h20M2,17.5h20", width = 1.8f) }
    }

    /** Skip back. The center is free for the number of seconds. */
    val SkipBack: ImageVector by lazy {
        icon("SkipBack", size = 48f) {
            stroke("M5,27A19,19 0 1 0 24,8L6,8M13,2L6,8L13,14", width = 3f)
        }
    }

    val SkipForward: ImageVector by lazy {
        icon("SkipForward", size = 48f) {
            stroke("M43,27A19,19 0 1 1 24,8L42,8M35,2L42,8L35,14", width = 3f)
        }
    }

    private fun icon(
        name: String,
        size: Float = 24f,
        autoMirror: Boolean = false,
        paths: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = "Ui.$name",
        defaultWidth = size.dp,
        defaultHeight = size.dp,
        viewportWidth = size,
        viewportHeight = size,
        autoMirror = autoMirror
    ).apply(paths).build()

    private fun ImageVector.Builder.fill(path: String) {
        addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black))
    }

    private fun ImageVector.Builder.stroke(path: String, width: Float = 2f, alpha: Float = 1f) {
        addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeAlpha = alpha,
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        )
    }
}
