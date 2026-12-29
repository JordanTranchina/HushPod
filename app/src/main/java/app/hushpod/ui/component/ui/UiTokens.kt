package app.hushpod.ui.component.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hushpod.ui.theme.LocalDarkTheme

/*
 * The components in this package follow the shadcn/ui approach: small components that live in the
 * app's own code, take a variant instead of many style parameters, and read semantic tokens instead
 * of fixed colors. The look (colors, sizes, spacing) follows Pocket Casts.
 */

/** Semantic colors, named as in shadcn/ui. They read the app's color scheme, so every palette works. */
object UiColors {
    /** Top bars and list screens. */
    val background: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface

    /** The deeper page color behind the podcast page, Discover and Profile. */
    val page: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainerLowest

    /** The tab bar. */
    val navigation: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainerLow

    val foreground: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface

    val mutedForeground: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant

    /** Icons that aren't the main action. */
    val icon: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline

    val border: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant

    /** Fill of search fields. */
    val input: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainer

    val accent: Color
        @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primary

    /** Downloaded and subscribed marks. */
    val success: Color
        @Composable @ReadOnlyComposable get() =
            if (LocalDarkTheme.current) Color(0xFF78D549) else Color(0xFF3B8E15)
}

object UiRadius {
    val artwork = RoundedCornerShape(4.dp)
    val control = RoundedCornerShape(8.dp)
    val card = RoundedCornerShape(12.dp)
}

object UiSpacing {
    /** Space between the screen edge and the content. */
    val screen = 16.dp
}

object UiText {
    val screenTitle = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp
    )
    val pageTitle = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp
    )
    val rowTitle = TextStyle(
        fontFamily = FontFamily.Default, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.3.sp
    )
    val rowSubtitle = TextStyle(
        fontFamily = FontFamily.Default, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.3.sp
    )
    val episodeTitle = TextStyle(
        fontFamily = FontFamily.Default, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.15.sp
    )
    val overline = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp,
        letterSpacing = 0.8.sp
    )
    val label = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 20.sp,
        letterSpacing = 0.3.sp
    )
    val menu = TextStyle(
        fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp
    )
}
