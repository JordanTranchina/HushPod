package app.hushpod.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

// Pocket Casts uses the system font (Roboto), so the text styles do too. The names stay as in the
// original HushPod, so that its updates merge more easily.
fun googleSans(): FontFamily = FontFamily.Default

fun googleSansCode(): FontFamily = FontFamily.Default

fun googleSansChunky(): FontFamily = FontFamily.Default

fun googleSansVeryChunky(): FontFamily = FontFamily.Default

fun googleSansDisplay(): FontFamily = FontFamily.Default

val defaultTypography = Typography()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val Typography = defaultTypography.copy(
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = googleSans()),

    displayMedium = defaultTypography.displayMedium.copy(fontFamily = googleSans()),
    displayMediumEmphasized = defaultTypography.displayMediumEmphasized.copy(
        fontFamily = googleSansDisplay()
    ),

    displaySmall = defaultTypography.displaySmall.copy(fontFamily = googleSans()),
    displaySmallEmphasized = defaultTypography.displaySmallEmphasized.copy(
        fontFamily = googleSansDisplay()
    ),

    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = googleSans()),
    headlineLargeEmphasized = defaultTypography.headlineLargeEmphasized.copy(
        fontWeight = FontWeight.SemiBold,
        fontFamily = googleSansChunky()
    ),

    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = googleSans()),
    headlineMediumEmphasized = defaultTypography.headlineMediumEmphasized.copy(
        fontFamily = googleSansChunky()
    ),

    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = googleSans()),

    titleLarge = defaultTypography.titleLarge.copy(fontFamily = googleSans()),

    titleMedium = defaultTypography.titleMedium.copy(fontFamily = googleSans()),
    titleMediumEmphasized = defaultTypography.titleMediumEmphasized.copy(
        fontFamily = googleSansChunky()
    ),

    titleSmall = defaultTypography.titleSmall.copy(fontFamily = googleSans()),
    titleSmallEmphasized = defaultTypography.titleSmallEmphasized.copy(
        fontFamily = googleSansChunky()
    ),

    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = googleSans()),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = googleSans()),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = googleSans()),

    labelLarge = defaultTypography.labelLarge.copy(fontFamily = googleSans()),
    labelLargeEmphasized = defaultTypography.labelLargeEmphasized.copy(
        fontFamily = googleSansVeryChunky()
    ),

    labelMedium = defaultTypography.labelMedium.copy(fontFamily = googleSans()),
    labelMediumEmphasized = defaultTypography.labelMediumEmphasized.copy(
        fontFamily = googleSansCode()
    ),

    labelSmall = defaultTypography.labelSmall.copy(fontFamily = googleSans()),
    labelSmallEmphasized = defaultTypography.labelSmallEmphasized.copy(
        fontFamily = googleSansVeryChunky()
    ),
)