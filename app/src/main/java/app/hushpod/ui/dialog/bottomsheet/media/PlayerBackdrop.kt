package app.hushpod.ui.dialog.bottomsheet.media

import android.content.Context
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import app.hushpod.ui.component.ui.hasArtworkColor
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Size
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders the player's blurred-artwork background (R19).
 *
 * The blur radius stays fixed and only the alpha of the finished layer animates, so the blur isn't
 * calculated again for each frame of the fade.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerBackdropLayer(
    artworkUri: String?,
    enabled: Boolean,
    scrimColor: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var artwork by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(artworkUri, enabled) {
        if (artworkUri.isNullOrBlank()) {
            artwork = null
        } else if (enabled) {
            artwork = loadArtworkBitmap(context, artworkUri, targetPx = 240)
        }
    }
    val alpha = animateFloatAsState(
        targetValue = if (enabled && artwork != null) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "playerBackdropAlpha"
    )
    val isVisible by remember { derivedStateOf { alpha.value > 0f } }
    val bmp = artwork
    if (bmp != null && isVisible) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { this.alpha = alpha.value.coerceIn(0f, 1f) }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(radius = 48.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                    .playerBackdropImage(bmp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .playerBackdropScrim(scrimColor)
            )
        }
    }
}

private fun Modifier.playerBackdropImage(image: ImageBitmap): Modifier =
    drawBehind {
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, image.height),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
            alpha = 0.85f,
            filterQuality = FilterQuality.High
        )
    }

private fun Modifier.playerBackdropScrim(scrimColor: Color): Modifier =
    drawBehind {
        drawRect(
            brush = Brush.verticalGradient(
                0f to scrimColor,
                0.18f to scrimColor.copy(alpha = 0.55f),
                1f to scrimColor.copy(alpha = 0.70f),
                startY = 0f,
                endY = size.height
            ),
            topLeft = Offset.Zero,
            size = size
        )
    }

private suspend fun loadArtworkBitmap(context: Context, uri: String, targetPx: Int): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val request = ImageRequest.Builder(context)
                .data(uri)
                .size(Size(targetPx, targetPx))
                .allowHardware(false)
                .build()
            val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return@runCatching null
            Bitmap.createScaledBitmap(result.image.toBitmap(), targetPx, targetPx, true).asImageBitmap()
        }.getOrNull()
    }

/**
 * Blurs whatever is behind this sheet's window (R19, "Blur behind sheets"), where the device has
 * cross-window blur on.  Clears the flag when disabled, on dispose, or when cross-window blur is
 * turned off (e.g. Battery Saver).
 */
@Composable
fun BlurBehindSheetWindow(enabled: Boolean, radiusPx: Int = 48) {
    val view = LocalView.current
    val wm = remember(view) { view.context.getSystemService(WindowManager::class.java) }
    var crossWindowBlurEnabled by remember(wm) {
        mutableStateOf(wm?.isCrossWindowBlurEnabled == true)
    }

    DisposableEffect(wm) {
        if (wm == null) return@DisposableEffect onDispose { }
        val listener = java.util.function.Consumer<Boolean> { active ->
            crossWindowBlurEnabled = active
        }
        wm.addCrossWindowBlurEnabledListener(listener)
        onDispose {
            wm.removeCrossWindowBlurEnabledListener(listener)
        }
    }

    DisposableEffect(view, enabled, crossWindowBlurEnabled, radiusPx) {
        val window = (view.parent as? DialogWindowProvider)?.window
        fun applyBlur(active: Boolean) {
            if (window == null) return
            if (active) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply { blurBehindRadius = radiusPx }
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply { blurBehindRadius = 0 }
            }
        }
        applyBlur(enabled && crossWindowBlurEnabled)
        onDispose {
            applyBlur(false)
        }
    }
}

/** Applies the "Blur behind sheets" setting to the player sheet this is called from (R19). */
@Composable
fun PlayerSheetBlur() {
    val repo = app.hushpod.ui.helper.LocalSettingsRepository.current
    val enabled by repo.appearance.playerBlurSheets.collectAsState(initial = null)
    val flag = enabled ?: return
    BlurBehindSheetWindow(enabled = flag)
}

/**
 * The full player's colors, as in Pocket Casts: always dark, on a deep shade of the artwork's own
 * color, with white controls. Artwork without a clear color gives the neutral dark theme.
 */
internal object PlayerPalette {
    private val Neutral = Color(0xFF292B2E)
    private const val BACKGROUND_BRIGHTNESS = 0.15f

    fun background(seed: Int?, darkStyle: app.hushpod.AppDarkThemeStyle): Color {
        if (darkStyle == app.hushpod.AppDarkThemeStyle.AMOLED) return Color.Black
        if (seed == null || !hasArtworkColor(seed)) return Neutral
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seed, hsv)
        return Color.hsv(hue = hsv[0], saturation = hsv[1], value = BACKGROUND_BRIGHTNESS)
    }

    fun scheme(background: Color): androidx.compose.material3.ColorScheme {
        fun white(alpha: Float) = Color.White.copy(alpha = alpha).compositeOver(background)
        return app.hushpod.ui.theme.ClassicDarkColorScheme.copy(
            primary = Color.White,
            onPrimary = background,
            primaryContainer = white(0.16f),
            onPrimaryContainer = Color.White,
            secondary = white(0.8f),
            onSecondary = background,
            secondaryContainer = white(0.14f),
            onSecondaryContainer = Color.White,
            background = background,
            onBackground = Color.White,
            surface = background,
            onSurface = Color.White,
            surfaceVariant = white(0.21f),
            onSurfaceVariant = white(0.55f),
            surfaceTint = Color.White,
            inverseOnSurface = background,
            outline = white(0.5f),
            outlineVariant = white(0.15f),
            surfaceDim = background,
            surfaceBright = white(0.2f),
            surfaceContainerLowest = background,
            surfaceContainerLow = background,
            surfaceContainer = white(0.07f),
            surfaceContainerHigh = white(0.1f),
            surfaceContainerHighest = white(0.14f)
        )
    }
}

/**
 * The player's theme ([PlayerPalette]).
 *
 * A new color scheme recomposes the whole player, so the scheme changes once per episode. Only the
 * background fades: [content] gets it as a State, to read where the background is drawn.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerArtworkTheme(
    enable: Boolean,
    seedColor: Int?,
    content: @Composable (background: State<Color>) -> Unit
) {
    val darkStyle = app.hushpod.ui.theme.LocalDarkThemeStyle.current
    val target = remember(seedColor, enable, darkStyle) {
        PlayerPalette.background(seedColor.takeIf { enable }, darkStyle)
    }
    val background = androidx.compose.animation.animateColorAsState(
        targetValue = target,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "playerBackground"
    )
    val scheme = remember(target) { PlayerPalette.scheme(target) }
    androidx.compose.runtime.CompositionLocalProvider(
        app.hushpod.ui.theme.LocalDarkTheme provides true
    ) {
        androidx.compose.material3.MaterialExpressiveTheme(
            colorScheme = scheme,
            content = { content(background) }
        )
    }
}
