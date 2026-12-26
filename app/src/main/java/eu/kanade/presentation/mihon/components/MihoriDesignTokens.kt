package eu.kanade.presentation.mihon.components

// KMK -->
import android.content.Context
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeStyle

/** Soft, rounded geometry shared by the redesigned Mihori tabs. */
object MihoriShapes {
    val Card = RoundedCornerShape(20.dp)
    val Tile = RoundedCornerShape(16.dp)
    val Cover = RoundedCornerShape(14.dp)
    val Search = RoundedCornerShape(28.dp)
    val Pill = CircleShape
}

/** Calm motion that respects the system animator duration scale. */
object MihoriMotion {
    val Selection: AnimationSpec<Float> = spring(dampingRatio = 0.84f, stiffness = 260f)
    val Offset: AnimationSpec<Float> = spring(dampingRatio = 0.86f, stiffness = 240f)

    @Composable
    fun duration(millis: Int): Int {
        val context = LocalContext.current
        return remember(context, millis) { (millis * context.animatorDurationScale).toInt() }
    }

    @Composable
    fun tween(millis: Int): AnimationSpec<Float> = tween(durationMillis = duration(millis))

    @Composable
    fun <T> colorTween(millis: Int): AnimationSpec<T> = tween(durationMillis = duration(millis))
}

private val Context.animatorDurationScale: Float
    get() = android.provider.Settings.Global.getFloat(
        contentResolver,
        android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    )

/** Frosted surface style used when a custom background or blurred artwork sits behind chrome. */
@Composable
fun rememberMihoriFrost(tint: Color, blurRadius: Dp = 18.dp): HazeStyle = remember(tint, blurRadius) {
    HazeStyle(
        backgroundColor = Color.Transparent,
        tint = HazeDefaults.tint(tint),
        blurRadius = blurRadius,
    )
}

/** Tint used by frosted chrome; keeps readability with large text and AMOLED themes. */
@Composable
fun mihoriBarTint(alpha: Float = 1f): Color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
// KMK <--
