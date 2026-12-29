package app.hushpod.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.hushpod.AppColorPalette
import app.hushpod.AppContrast
import app.hushpod.AppDarkThemeStyle
import app.hushpod.AppPaletteStyle
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme

val LocalDarkTheme = staticCompositionLocalOf { false }
val LocalDarkThemeStyle = staticCompositionLocalOf { AppDarkThemeStyle.DEFAULT }

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

// AppColorPalette.CLASSIC: neutral surfaces and a blue accent. The dark values are measured from the
// Pocket Casts dark theme. In the light theme, the light accent is dark enough to read as text on white (WCAG AA).
private val ClassicLightColorScheme = lightColorScheme(
    primary = Color(0xFF0277BD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EEFB),
    onPrimaryContainer = Color(0xFF00344F),
    inversePrimary = Color(0xFF4FC3F7),
    secondary = Color(0xFF52616B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4EBF0),
    onSecondaryContainer = Color(0xFF1F2B33),
    tertiary = Color(0xFFC62828),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDAD6),
    onTertiaryContainer = Color(0xFF410002),
    background = Color.White,
    onBackground = Color(0xFF292B2E),
    surface = Color.White,
    onSurface = Color(0xFF292B2E),
    surfaceVariant = Color(0xFFEDEFF1),
    onSurfaceVariant = Color(0xFF5F666D),
    surfaceTint = Color(0xFF0277BD),
    inverseSurface = Color(0xFF292B2E),
    inverseOnSurface = Color(0xFFF5F6F7),
    outline = Color(0xFF7D858C),
    outlineVariant = Color(0xFFE0E3E6),
    surfaceDim = Color(0xFFE3E5E7),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color(0xFFF7F8F9),
    surfaceContainerLow = Color(0xFFFAFBFB),
    surfaceContainer = Color(0xFFEFF1F3),
    surfaceContainerHigh = Color(0xFFEBEEF0),
    surfaceContainerHighest = Color(0xFFE4E8EB)
)

internal val ClassicDarkColorScheme = darkColorScheme(
    primary = Color(0xFF33B8F4),
    onPrimary = Color(0xFF00344F),
    primaryContainer = Color(0xFF004B70),
    onPrimaryContainer = Color(0xFFD6EEFB),
    inversePrimary = Color(0xFF0277BD),
    secondary = Color(0xFFB6C5CF),
    onSecondary = Color(0xFF21303A),
    secondaryContainer = Color(0xFF37424A),
    onSecondaryContainer = Color(0xFFDCE6ED),
    tertiary = Color(0xFFFF8A80),
    onTertiary = Color(0xFF690005),
    tertiaryContainer = Color(0xFF93000A),
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF292B2E),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF292B2E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF3C3F41),
    onSurfaceVariant = Color(0xFF9C9FA4),
    surfaceTint = Color(0xFF33B8F4),
    inverseSurface = Color(0xFFFFFFFF),
    inverseOnSurface = Color(0xFF1A1B1D),
    outline = Color(0xFF8F97A4),
    outlineVariant = Color(0xFF393A3C),
    surfaceDim = Color(0xFF1A1B1D),
    surfaceBright = Color(0xFF525455),
    surfaceContainerLowest = Color(0xFF1A1B1D),
    surfaceContainerLow = Color(0xFF202124),
    surfaceContainer = Color(0xFF2E3032),
    surfaceContainerHigh = Color(0xFF393A3C),
    surfaceContainerHighest = Color(0xFF3C3F41)
)

fun ColorScheme.applyDarkStyle(style: AppDarkThemeStyle): ColorScheme = when (style) {
    AppDarkThemeStyle.DEFAULT -> this
    AppDarkThemeStyle.DIM -> copy(
        background = Color(0xFF191D24),
        surface = Color(0xFF191D24),
        surfaceDim = Color(0xFF14181E),
        surfaceBright = Color(0xFF282E38),
        surfaceContainerLowest = Color(0xFF12151B),
        surfaceContainerLow = Color(0xFF1E232B),
        surfaceContainer = Color(0xFF232831),
        surfaceContainerHigh = Color(0xFF2B313C),
        surfaceContainerHighest = Color(0xFF333A46)
    )
    AppDarkThemeStyle.AMOLED -> copy(
        background = Color(0xFF000000),
        surface = Color(0xFF000000),
        surfaceDim = Color(0xFF000000),
        surfaceBright = Color(0xFF181818),
        surfaceContainerLowest = Color(0xFF000000),
        surfaceContainerLow = Color(0xFF0A0A0A),
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1A1A1A),
        surfaceContainerHighest = Color(0xFF222222)
    )
    AppDarkThemeStyle.MIDNIGHT -> copy(
        background = Color(0xFF0B111E),
        surface = Color(0xFF0B111E),
        surfaceDim = Color(0xFF080D17),
        surfaceBright = Color(0xFF1D2840),
        surfaceContainerLowest = Color(0xFF070B14),
        surfaceContainerLow = Color(0xFF101727),
        surfaceContainer = Color(0xFF141D30),
        surfaceContainerHigh = Color(0xFF1B263D),
        surfaceContainerHighest = Color(0xFF222F4A)
    )
    AppDarkThemeStyle.WARM_DARK -> copy(
        background = Color(0xFF1A1614),
        surface = Color(0xFF1A1614),
        surfaceDim = Color(0xFF14110F),
        surfaceBright = Color(0xFF2D2723),
        surfaceContainerLowest = Color(0xFF110E0C),
        surfaceContainerLow = Color(0xFF201C19),
        surfaceContainer = Color(0xFF25201D),
        surfaceContainerHigh = Color(0xFF2E2824),
        surfaceContainerHighest = Color(0xFF37302B)
    )
    AppDarkThemeStyle.FOREST -> copy(
        background = Color(0xFF0E1813),
        surface = Color(0xFF0E1813),
        surfaceDim = Color(0xFF0A120E),
        surfaceBright = Color(0xFF1E3027),
        surfaceContainerLowest = Color(0xFF080F0B),
        surfaceContainerLow = Color(0xFF131F19),
        surfaceContainer = Color(0xFF17251E),
        surfaceContainerHigh = Color(0xFF1F3027),
        surfaceContainerHighest = Color(0xFF273B30)
    )
}

/** MaterialKolor's palette style for an [AppPaletteStyle]. */
fun AppPaletteStyle.toMaterialKolor(): PaletteStyle = when (this) {
    AppPaletteStyle.TONAL -> PaletteStyle.TonalSpot
    AppPaletteStyle.VIBRANT -> PaletteStyle.Vibrant
    AppPaletteStyle.EXPRESSIVE -> PaletteStyle.Expressive
    AppPaletteStyle.NEUTRAL -> PaletteStyle.Neutral
}

/** The seed color a palette builds its scheme from ([AppColorPalette.CUSTOM] uses [customSeedColor]). */
fun AppColorPalette.seedColor(customSeedColor: Long): Color =
    Color(if (this == AppColorPalette.CUSTOM) customSeedColor else seedColorHex)

/**
 * The app's color scheme for the given settings, before the dark background style is applied.
 *
 * - [dynamicColor] uses the wallpaper colors and ignores palette, style and contrast.
 * - [AppColorPalette.DEFAULT] with Tonal style and Standard contrast keeps the original static
 *   purple scheme, so existing installs look exactly as before.
 * - [AppColorPalette.CLASSIC] with the same settings is the app's own default scheme.
 * - Everything else is generated by MaterialKolor from the palette's seed color.
 *
 * Public so Settings → Appearance can preview a choice before it is saved.
 */
@Composable
fun rememberBaseColorScheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    colorPalette: AppColorPalette,
    customSeedColor: Long = AppColorPalette.CUSTOM.seedColorHex,
    paletteStyle: AppPaletteStyle = AppPaletteStyle.TONAL,
    contrast: AppContrast = AppContrast.STANDARD
): ColorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    colorPalette == AppColorPalette.DEFAULT &&
        paletteStyle == AppPaletteStyle.TONAL &&
        contrast == AppContrast.STANDARD -> {
        if (darkTheme) DarkColorScheme else LightColorScheme
    }
    colorPalette == AppColorPalette.CLASSIC &&
        paletteStyle == AppPaletteStyle.TONAL &&
        contrast == AppContrast.STANDARD -> {
        if (darkTheme) ClassicDarkColorScheme else ClassicLightColorScheme
    }
    else -> {
        rememberDynamicColorScheme(
            seedColor = colorPalette.seedColor(customSeedColor),
            isDark = darkTheme,
            style = paletteStyle.toMaterialKolor(),
            contrastLevel = contrast.level
        )
    }
}

/** [rememberBaseColorScheme] plus the dark background style, i.e. exactly what [PodiumTheme] uses. */
@Composable
fun rememberAppColorScheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    darkThemeStyle: AppDarkThemeStyle,
    colorPalette: AppColorPalette,
    customSeedColor: Long = AppColorPalette.CUSTOM.seedColorHex,
    paletteStyle: AppPaletteStyle = AppPaletteStyle.TONAL,
    contrast: AppContrast = AppContrast.STANDARD
): ColorScheme {
    val baseScheme = rememberBaseColorScheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        colorPalette = colorPalette,
        customSeedColor = customSeedColor,
        paletteStyle = paletteStyle,
        contrast = contrast
    )
    return if (darkTheme) baseScheme.applyDarkStyle(darkThemeStyle) else baseScheme
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PodiumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    darkThemeStyle: AppDarkThemeStyle = AppDarkThemeStyle.DEFAULT,
    colorPalette: AppColorPalette = AppColorPalette.CLASSIC,
    customSeedColor: Long = AppColorPalette.CUSTOM.seedColorHex,
    paletteStyle: AppPaletteStyle = AppPaletteStyle.TONAL,
    contrast: AppContrast = AppContrast.STANDARD,
    content: @Composable () -> Unit
) {
    val colorScheme = rememberAppColorScheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        darkThemeStyle = darkThemeStyle,
        colorPalette = colorPalette,
        customSeedColor = customSeedColor,
        paletteStyle = paletteStyle,
        contrast = contrast
    )

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalDarkThemeStyle provides darkThemeStyle
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
