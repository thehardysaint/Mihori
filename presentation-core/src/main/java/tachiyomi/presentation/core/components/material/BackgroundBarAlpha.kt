package tachiyomi.presentation.core.components.material

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Mihori: how opaque the top app bar / bottom navigation are while the custom app background is
 * shown. Both are 1f (fully opaque) unless the background is active, so nothing changes by default.
 */
val LocalTopBarAlpha = compositionLocalOf { 1f }
val LocalBottomBarAlpha = compositionLocalOf { 1f }

fun Color.withBarAlpha(alpha: Float): Color {
    if (alpha >= 1f) return this
    // A small floor keeps the bar readable over a busy background.
    return copy(alpha = this.alpha * alpha.coerceIn(0.2f, 1f))
}
