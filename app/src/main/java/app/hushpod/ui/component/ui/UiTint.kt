package app.hushpod.ui.component.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** WCAG contrast between two opaque colors. */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return if (la > lb) la / lb else lb / la
}

/** True for a color taken from artwork. 0 and -1 mean "not read yet" and "none found". */
fun hasArtworkColor(seed: Int?): Boolean = seed != null && seed != 0 && seed != -1 && seed != 1

/**
 * The show's own color, for play buttons and links on [background]. Artwork can be nearly the same
 * color as the page, so this moves it toward white or black until it has [minContrast].
 */
fun artworkTint(seed: Int, background: Color, minContrast: Float = 3f): Color {
    val base = Color(seed).copy(alpha = 1f)
    val target = if (background.luminance() < 0.18f) Color.White else Color.Black
    var step = 0f
    while (step < 1f) {
        val candidate = lerp(base, target, step)
        if (contrastRatio(candidate, background) >= minContrast) return candidate
        step += 0.05f
    }
    return target
}

/** [artworkTint], or [fallback] while the artwork has no color. */
@Composable
fun rememberArtworkTint(
    seed: Int?,
    background: Color = UiColors.page,
    fallback: Color = UiColors.accent,
    minContrast: Float = 3f
): Color = remember(seed, background, fallback, minContrast) {
    if (seed != null && hasArtworkColor(seed)) artworkTint(seed, background, minContrast) else fallback
}
