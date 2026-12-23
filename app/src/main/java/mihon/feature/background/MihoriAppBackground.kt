package mihon.feature.background

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws the configured background with its adjustments. Purely visual: it never throws on a
 * missing or broken file, it just draws the fallback color.
 */
@Composable
fun MihoriAppBackground(
    preferences: BackgroundPreferences,
    modifier: Modifier = Modifier,
    parallaxOffset: Float = 0f,
) {
    val type = preferences.type.get()
    if (type == BackgroundType.NONE) return

    val context = LocalContext.current
    val dim = preferences.dim.get() / 100f
    val opacity = preferences.opacity.get() / 100f
    val brightness = preferences.brightness.get() / 100f
    val saturation = preferences.saturation.get() / 100f
    val blur = preferences.blur.get()
    val readability = preferences.readability.get()

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = opacity
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blur > 0) {
                    val radius = blur * 0.4f * density
                    renderEffect = RenderEffect
                        .createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                }
            },
    ) {
        when (type) {
            BackgroundType.COLOR -> Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(preferences.color.get())),
            )
            BackgroundType.GRADIENT -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(preferences.gradientStart.get()),
                                Color(preferences.gradientEnd.get()),
                            ),
                            start = Offset.Zero,
                            end = gradientEnd(preferences.gradientAngle.get()),
                        ),
                    ),
            )
            BackgroundType.IMAGE, BackgroundType.GIF -> {
                val file = preferences.imagePath.get().takeIf { it.isNotBlank() }?.let(::File)
                if (file?.isFile == true) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(file).build(),
                        contentDescription = null,
                        contentScale = when (preferences.fit.get()) {
                            BackgroundFit.FILL -> ContentScale.FillBounds
                            BackgroundFit.FIT -> ContentScale.Fit
                            BackgroundFit.CROP -> ContentScale.Crop
                            BackgroundFit.CENTER -> ContentScale.Inside
                        },
                        colorFilter = ColorFilter.colorMatrix(
                            ColorMatrix().apply { setToSaturation(saturation) },
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(y = parallaxOffset.dp),
                    )
                }
            }
            BackgroundType.NONE -> Unit
        }

        if (brightness < 1f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 1f - brightness)))
        }
        val scrim = (dim + if (readability) READABILITY_SCRIM else 0f).coerceIn(0f, 1f)
        if (scrim > 0f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrim)))
        }
    }
}

/**
 * Makes the app surfaces translucent so the background shows through. At 1.0 (the default)
 * nothing changes. A floor keeps text readable even at the lowest setting.
 */
fun ColorScheme.withBackgroundAlpha(alpha: Float): ColorScheme {
    if (alpha >= 1f) return this
    val a = alpha.coerceIn(0.35f, 1f)
    return copy(
        background = background.copy(alpha = a),
        surface = surface.copy(alpha = a),
        surfaceVariant = surfaceVariant.copy(alpha = a),
        surfaceContainerLowest = surfaceContainerLowest.copy(alpha = a),
        surfaceContainerLow = surfaceContainerLow.copy(alpha = a),
        surfaceContainer = surfaceContainer.copy(alpha = a),
        surfaceContainerHigh = surfaceContainerHigh.copy(alpha = a),
        surfaceContainerHighest = surfaceContainerHighest.copy(alpha = a),
    )
}

private const val READABILITY_SCRIM = 0.15f

private fun gradientEnd(angle: Int): Offset {
    val radians = angle * PI / 180
    return Offset(cos(radians).toFloat() * 1000f, sin(radians).toFloat() * 1000f)
}
