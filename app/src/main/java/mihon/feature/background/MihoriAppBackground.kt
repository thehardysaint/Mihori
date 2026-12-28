package mihon.feature.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import tachiyomi.core.common.preference.Preference
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix

/**
 * Draws the configured background with its adjustments. Purely visual: it never throws on a
 * missing or broken file, it just draws the fallback color.
 *
 * @param parallaxOffset scroll-driven offset in pixels, only used when parallax is enabled. It is a
 * lambda so it can be read in the draw/layer phase without recomposing on every scroll frame.
 */
@Composable
fun MihoriAppBackground(
    preferences: BackgroundPreferences,
    modifier: Modifier = Modifier,
    parallaxOffset: () -> Offset = { Offset.Zero },
) {
    // KMK -->
    // Observe every setting unconditionally so changes apply live, without an app restart.
    val type = preferences.type.observe()
    val color = preferences.color.observe()
    val gradientStart = preferences.gradientStart.observe()
    val gradientEnd = preferences.gradientEnd.observe()
    val gradientAngle = preferences.gradientAngle.observe()
    val imagePath = preferences.imagePath.observe()
    val dim = preferences.dim.observe() / 100f
    val opacity = preferences.opacity.observe() / 100f
    val brightness = preferences.brightness.observe() / 100f
    val saturation = preferences.saturation.observe() / 100f
    val blur = preferences.blur.observe()
    val readability = preferences.readability.observe()
    val zoom = preferences.zoom.observe() / 100f
    val offsetX = preferences.positionX.observe() / 100f
    val offsetY = preferences.positionY.observe() / 100f
    val fit = preferences.fit.observe()
    val parallaxEnabled = preferences.parallax.observe()
    val animated = preferences.animateGif.observe()
    val speed = preferences.gifSpeed.observe() / 100f
    if (type == BackgroundType.NONE) return
    // KMK <--

    val context = LocalContext.current
    val file = imagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isFile }

    val playing = rememberIsResumed()
    val powerSave = rememberPowerSaveMode()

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
                    .background(Color(color)),
            )
            BackgroundType.GRADIENT -> Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(gradientStart),
                                Color(gradientEnd),
                            ),
                            start = Offset.Zero,
                            end = gradientEnd(gradientAngle),
                        ),
                    ),
            )
            BackgroundType.IMAGE, BackgroundType.GIF -> if (file != null) {
                if (type == BackgroundType.GIF && isGif(file)) {
                    GifBackground(
                        file = file,
                        fit = fit,
                        zoom = zoom,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        parallaxEnabled = parallaxEnabled,
                        parallax = parallaxOffset,
                        saturation = saturation,
                        speed = speed,
                        playing = playing,
                        still = powerSave || !animated,
                    )
                } else if (type == BackgroundType.GIF) {
                    // Animated WebP (and similar): Coil keeps the animation, but it has no
                    // speed or pause control. Still images never take this path.
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(file).build(),
                        contentDescription = null,
                        contentScale = fit.toContentScale(),
                        colorFilter = ColorFilter.colorMatrix(
                            ComposeColorMatrix().apply { setToSaturation(saturation) },
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val p = if (parallaxEnabled) parallaxOffset() else Offset.Zero
                                scaleX = zoom
                                scaleY = zoom
                                translationX = offsetX * size.width + p.x
                                translationY = offsetY * size.height + p.y
                            },
                    )
                } else {
                    StillBackground(
                        file = file,
                        fit = fit,
                        zoom = zoom,
                        offsetX = offsetX,
                        offsetY = offsetY,
                        parallaxEnabled = parallaxEnabled,
                        parallax = parallaxOffset,
                        saturation = saturation,
                        // RenderEffect needs Android 12+, so older versions get a blurred copy.
                        preBlur = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) blur else 0,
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

@Composable
private fun StillBackground(
    file: File,
    fit: BackgroundFit,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    parallaxEnabled: Boolean,
    parallax: () -> Offset,
    saturation: Float,
    preBlur: Int,
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, file, preBlur) {
        value = withIoContext { runCatching { loadBitmap(file)?.let { blur(preBlur, it) } }.getOrNull() }
    }
    bitmap?.let {
        Image(
            bitmap = it.asImageBitmap(),
            contentDescription = null,
            contentScale = fit.toContentScale(),
            colorFilter = ColorFilter.colorMatrix(
                ComposeColorMatrix().apply { setToSaturation(saturation) },
            ),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = if (parallaxEnabled) parallax() else Offset.Zero
                    scaleX = zoom
                    scaleY = zoom
                    translationX = offsetX * size.width + p.x
                    translationY = offsetY * size.height + p.y
                },
        )
    }
}

@Suppress("DEPRECATION")
@Composable
private fun GifBackground(
    file: File,
    fit: BackgroundFit,
    zoom: Float,
    offsetX: Float,
    offsetY: Float,
    parallaxEnabled: Boolean,
    parallax: () -> Offset,
    saturation: Float,
    speed: Float,
    playing: Boolean,
    still: Boolean,
) {
    val movie = remember(file) { runCatching { Movie.decodeFile(file.absolutePath) }.getOrNull() }
    if (movie == null || movie.width() <= 0 || movie.height() <= 0) {
        StillBackground(file, fit, zoom, offsetX, offsetY, parallaxEnabled, parallax, saturation, preBlur = 0)
        return
    }

    var time by remember(movie) { mutableLongStateOf(0L) }
    val duration = movie.duration().coerceAtLeast(1)

    LaunchedEffect(movie, playing, still, speed) {
        if (!playing || still || speed <= 0f) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                val delta = now - last
                last = now
                time = (time + (delta * speed).toLong()) % duration
            }
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        val paint = Paint().apply {
            colorFilter = if (saturation != 1f) {
                ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(saturation) })
            } else {
                null
            }
        }
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val save = native.saveLayer(null, paint)
            val p = if (parallaxEnabled) parallax() else Offset.Zero
            val scale = max(size.width / movie.width(), size.height / movie.height()) * zoom
            native.translate(
                size.width / 2f + offsetX * size.width + p.x,
                size.height / 2f + offsetY * size.height + p.y,
            )
            native.scale(scale, scale)
            native.translate(-movie.width() / 2f, -movie.height() / 2f)
            movie.setTime(time.toInt())
            movie.draw(native, 0f, 0f)
            native.restoreToCount(save)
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

// KMK -->
/** Live value of a preference: recomposes when the setting changes, no restart needed. */
@Composable
private fun <T> Preference<T>.observe(): T {
    val state by produceState(initialValue = get()) {
        changes().collect { value = it }
    }
    return state
}
// KMK <--

@Composable
private fun rememberIsResumed(): Boolean {
    val owner = LocalLifecycleOwner.current
    var resumed by remember {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return resumed
}

@Composable
private fun rememberPowerSaveMode(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    var powerSave by remember { mutableStateOf(manager?.isPowerSaveMode == true) }
    DisposableEffect(context, manager) {
        if (manager == null) {
            onDispose {}
        } else {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    powerSave = manager.isPowerSaveMode
                }
            }
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            onDispose { runCatching { context.unregisterReceiver(receiver) } }
        }
    }
    return powerSave
}

private fun isGif(file: File): Boolean = runCatching {
    file.inputStream().use { input ->
        val header = ByteArray(6)
        input.read(header) == 6 &&
            header[0] == 'G'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == '8'.code.toByte()
    }
}.getOrDefault(false)

private fun loadBitmap(file: File): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > MAX_DECODE_SIDE * 2 || bounds.outHeight / sample > MAX_DECODE_SIDE * 2) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(file.absolutePath, options)
}

/** Cheap pre-Android-12 blur: downscale then upscale with bilinear filtering. */
private fun blur(strength: Int, source: Bitmap): Bitmap {
    if (strength <= 0) return source
    val factor = (1f / (1f + strength * 0.15f)).coerceIn(0.05f, 1f)
    if (factor >= 1f) return source
    val small = Bitmap.createScaledBitmap(
        source,
        (source.width * factor).toInt().coerceAtLeast(1),
        (source.height * factor).toInt().coerceAtLeast(1),
        true,
    )
    val result = Bitmap.createScaledBitmap(small, source.width, source.height, true)
    if (small !== source && small !== result) small.recycle()
    if (result !== source) source.recycle()
    return result
}

private suspend fun <T> withIoContext(block: () -> T): T = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }

private fun BackgroundFit.toContentScale(): ContentScale = when (this) {
    BackgroundFit.FILL -> ContentScale.FillBounds
    BackgroundFit.FIT -> ContentScale.Fit
    BackgroundFit.CROP -> ContentScale.Crop
    BackgroundFit.CENTER -> ContentScale.Inside
}

private const val READABILITY_SCRIM = 0.15f
private const val MAX_DECODE_SIDE = 2048

private fun gradientEnd(angle: Int): Offset {
    val radians = angle * PI / 180
    return Offset(cos(radians).toFloat() * 1000f, sin(radians).toFloat() * 1000f)
}
