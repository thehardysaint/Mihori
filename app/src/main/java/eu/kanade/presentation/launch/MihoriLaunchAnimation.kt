package eu.kanade.presentation.launch

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.tachiyomi.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Minimal launch animation: white screen, the glyph fades and scales in while the background
 * settles into the configured brand color, then the app name appears before fading out.
 */
@Composable
fun MihoriLaunchAnimation(
    background: Color,
    onFinished: () -> Unit,
) {
    var settled by remember { mutableStateOf(false) }
    val color by animateColorAsState(
        targetValue = if (settled) background else Color.White,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
    )
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.82f) }
    val nameAlpha = remember { Animatable(0f) }
    val screenAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        launch { logoScale.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        delay(250)
        settled = true
        delay(720)
        nameAlpha.animateTo(1f, tween(400, easing = FastOutSlowInEasing))
        delay(550)
        screenAlpha.animateTo(0f, tween(300))
        onFinished()
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val glyphColor = lerp(Color.Black, Color.White, 1f - color.luminance())
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = screenAlpha.value }
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(R.drawable.ic_mihori),
                    contentDescription = null,
                    tint = glyphColor,
                    modifier = Modifier
                        .size(120.dp)
                        .graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                        },
                )
                Text(
                    text = "Mihori",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.graphicsLayer { alpha = nameAlpha.value },
                )
            }
        }
    }
}
