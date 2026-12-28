package eu.kanade.presentation.launch

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.launch
import tachiyomi.i18n.kmk.KMR

enum class LaunchAnimationSpeed(val factor: Float) {
    SLOW(1.6f),
    NORMAL(1f),
    FAST(0.65f),
}

enum class LaunchBackground {
    THEME,
    DARK,
    LIGHT,
    CUSTOM,
}

enum class LaunchAnimation(
    val id: String,
    val titleRes: StringResource,
) {
    PREMIUM("premium", KMR.strings.launch_animation_premium),
    INK("ink", KMR.strings.launch_animation_ink),
    RING("ring", KMR.strings.launch_animation_ring),
    TYPEWRITER("typewriter", KMR.strings.launch_animation_typewriter),
    GLOW("glow", KMR.strings.launch_animation_glow),
    FADE("fade", KMR.strings.launch_animation_fade),
    NONE("none", KMR.strings.launch_animation_none),
    ;

    companion object {
        fun fromId(id: String?): LaunchAnimation = entries.firstOrNull { it.id == id } ?: PREMIUM
    }
}

@Composable
fun launchBackgroundColor(background: LaunchBackground, customColor: Int): Color = when (background) {
    LaunchBackground.THEME -> MaterialTheme.colorScheme.background
    LaunchBackground.DARK -> Color(0xFF0F0F10)
    LaunchBackground.LIGHT -> Color.White
    LaunchBackground.CUSTOM -> Color(customColor)
}

/**
 * Plays the selected launch animation and calls [onFinished] when it is done (or skipped).
 * Variants share one progress clock, so adding a new one means adding a branch below.
 */
@Composable
fun MihoriLaunchAnimation(
    animation: LaunchAnimation,
    background: Color,
    showName: Boolean,
    speed: Float,
    tapToSkip: Boolean,
    onFinished: () -> Unit,
) {
    if (animation == LaunchAnimation.NONE) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }

    // KMK -->
    var finished by remember { mutableStateOf(false) }
    val finish = {
        if (!finished) {
            finished = true
            onFinished()
        }
    }
    // KMK <--

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val progress = rememberLaunchProgress((BASE_DURATION_MS * speed).toInt(), finish)
        val scope = rememberCoroutineScope()
        val skipModifier = if (tapToSkip) {
            Modifier.clickable {
                scope.launch {
                    progress.animateTo(1f, tween(120, easing = FastOutSlowInEasing))
                    finish()
                }
            }
        } else {
            Modifier
        }

        when (animation) {
            LaunchAnimation.PREMIUM -> PremiumAnimation(progress.value, background, showName, skipModifier)
            LaunchAnimation.INK -> InkAnimation(progress.value, background, showName, skipModifier)
            LaunchAnimation.RING -> RingAnimation(progress.value, background, showName, skipModifier)
            LaunchAnimation.TYPEWRITER -> TypewriterAnimation(progress.value, background, showName, skipModifier)
            LaunchAnimation.GLOW -> GlowAnimation(progress.value, background, showName, skipModifier)
            LaunchAnimation.FADE -> FadeAnimation(progress.value, background, showName, skipModifier)
            LaunchAnimation.NONE -> Unit
        }
    }
}

// KMK -->
@Composable
private fun rememberLaunchProgress(durationMs: Int, onFinished: () -> Unit): Animatable<Float, AnimationVector1D> {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMs, easing = LinearEasing))
        onFinished()
    }
    return progress
}
// KMK <--

private const val BASE_DURATION_MS = 1900

private fun Float.phase(start: Float, end: Float): Float = ((this - start) / (end - start)).coerceIn(0f, 1f)

private fun easeOut(value: Float): Float = 1f - (1f - value) * (1f - value)

@Composable
private fun Glyph(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Icon(
        painter = painterResource(R.drawable.ic_mihori),
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}

@Composable
private fun AppName(
    color: Color,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "Mihori",
        color = color.copy(alpha = color.alpha * alpha),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

@Composable
private fun PremiumAnimation(p: Float, background: Color, showName: Boolean, modifier: Modifier) {
    val backgroundColor by animateColorAsState(
        targetValue = if (p >= 0.2f) background else Color.White,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "launch-background",
    )
    val glyphColor = lerp(Color.Black, Color.White, 1f - backgroundColor.luminance())
    val fadeOut = 1f - p.phase(0.9f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .graphicsLayer { alpha = fadeOut },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Glyph(
                tint = glyphColor,
                modifier = Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        alpha = easeOut(p.phase(0f, 0.3f))
                        val scale = 0.82f + 0.18f * easeOut(p.phase(0f, 0.5f))
                        scaleX = scale
                        scaleY = scale
                    },
            )
            if (showName) {
                AppName(
                    color = glyphColor,
                    alpha = easeOut(p.phase(0.55f, 0.75f)),
                )
            }
        }
    }
}

@Composable
private fun InkAnimation(p: Float, background: Color, showName: Boolean, modifier: Modifier) {
    val reveal = easeOut(p.phase(0.05f, 0.55f))
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .graphicsLayer { alpha = 1f - p.phase(0.9f, 1f) },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Glyph(
                tint = Color.White,
                modifier = Modifier
                    .size(120.dp)
                    .graphicsLayer { rotationZ = -4f + 4f * reveal }
                    .drawWithContent {
                        clipRect(right = size.width * reveal) {
                            this@drawWithContent.drawContent()
                        }
                    },
            )
            if (showName) {
                AppName(color = Color.White, alpha = easeOut(p.phase(0.6f, 0.8f)))
            }
        }
    }
}

@Composable
private fun RingAnimation(p: Float, background: Color, showName: Boolean, modifier: Modifier) {
    val ring = easeOut(p.phase(0f, 0.5f))
    val stamp = easeOut(p.phase(0.45f, 0.72f))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .graphicsLayer { alpha = 1f - p.phase(0.92f, 1f) },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * ring,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx()),
                    )
                }
                Glyph(
                    tint = Color.White,
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            alpha = stamp
                            val scale = 0.6f + 0.4f * stamp
                            scaleX = scale
                            scaleY = scale
                        },
                )
            }
            if (showName) {
                AppName(color = Color.White, alpha = easeOut(p.phase(0.7f, 0.85f)))
            }
        }
    }
}

@Composable
private fun TypewriterAnimation(p: Float, background: Color, showName: Boolean, modifier: Modifier) {
    val name = "Mihori"
    val typed = (p.phase(0.35f, 0.8f) * name.length).toInt().coerceIn(0, name.length)
    val cursor = if ((p * 12).toInt() % 2 == 0) "|" else " "

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .graphicsLayer { alpha = 1f - p.phase(0.92f, 1f) },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Glyph(
                tint = Color.White,
                modifier = Modifier
                    .size(110.dp)
                    .graphicsLayer { alpha = easeOut(p.phase(0f, 0.25f)) },
            )
            if (showName) {
                Text(
                    text = name.take(typed) + cursor,
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 28.sp,
                )
            }
        }
    }
}

@Composable
private fun GlowAnimation(p: Float, background: Color, showName: Boolean, modifier: Modifier) {
    val pulse = easeOut(p.phase(0f, 0.4f)) * (1f - 0.3f * p.phase(0.5f, 1f))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .graphicsLayer { alpha = 1f - p.phase(0.92f, 1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * (0.15f + 0.3f * pulse)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.35f * pulse), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Glyph(
                tint = Color.White,
                modifier = Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        alpha = easeOut(p.phase(0.05f, 0.35f))
                        val scale = 0.9f + 0.1f * pulse
                        scaleX = scale
                        scaleY = scale
                    },
            )
            if (showName) {
                AppName(color = Color.White, alpha = easeOut(p.phase(0.55f, 0.75f)))
            }
        }
    }
}

@Composable
private fun FadeAnimation(p: Float, background: Color, showName: Boolean, modifier: Modifier) {
    val alpha = easeOut(p.phase(0.1f, 0.6f)) * (1f - p.phase(0.85f, 1f))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Glyph(
                tint = Color.White,
                modifier = Modifier
                    .size(110.dp)
                    .graphicsLayer { this.alpha = alpha },
            )
            if (showName) {
                AppName(color = Color.White, alpha = alpha)
            }
        }
    }
}
