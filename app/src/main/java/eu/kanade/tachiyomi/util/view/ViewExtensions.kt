@file:Suppress("NOTHING_TO_INLINE")

package eu.kanade.tachiyomi.util.view

import android.content.res.Resources
import android.graphics.Rect
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.MenuRes
import androidx.appcompat.R
import androidx.appcompat.widget.PopupMenu
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.theme.TachiyomiTheme
import mihon.feature.background.BackgroundPreferences
import mihon.feature.background.BackgroundScope
import mihon.feature.background.BackgroundType
import mihon.feature.background.MihoriAppBackground
import mihon.feature.background.withBackgroundAlpha
import tachiyomi.presentation.core.components.material.LocalBottomBarAlpha
import tachiyomi.presentation.core.components.material.LocalTopBarAlpha
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

inline fun ComponentActivity.setComposeContent(
    parent: CompositionContext? = null,
    crossinline backgroundVisible: () -> Boolean = { true },
    crossinline content: @Composable () -> Unit,
) {
    setContent(parent) {
        TachiyomiTheme {
            // KMK -->
            // Not every activity (e.g. the crash handler's process) has the full DI scope.
            val backgroundPreferences = remember {
                runCatching { Injekt.get<BackgroundPreferences>() }.getOrNull()
            }
            val backgroundType = backgroundPreferences?.type?.get() ?: BackgroundType.NONE
            val backgroundScope = backgroundPreferences?.scope?.get() ?: BackgroundScope.ALL
            // "Tabs only" hides the background on pushed screens (the caller tracks that).
            val hasBackground = backgroundPreferences != null &&
                backgroundType != BackgroundType.NONE &&
                (backgroundScope == BackgroundScope.ALL || backgroundVisible())
            val cardOpacity = (backgroundPreferences?.cardOpacity?.get() ?: 100) / 100f
            val topBarAlpha = (backgroundPreferences?.topBarOpacity?.get() ?: 100) / 100f
            val bottomBarAlpha = (backgroundPreferences?.bottomBarOpacity?.get() ?: 100) / 100f
            val parallaxEnabled = backgroundPreferences?.parallax?.get() == true
            val parallax = remember { mutableStateOf(Offset.Zero) }
            val maxParallax = with(LocalDensity.current) { 80.dp.toPx() }
            val parallaxConnection = remember(parallaxEnabled, maxParallax) {
                if (!parallaxEnabled) {
                    null
                } else {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            // Observe scrolls from any screen and move the background slower.
                            parallax.value = (parallax.value - available * 0.15f).let {
                                Offset(
                                    it.x.coerceIn(-maxParallax, maxParallax),
                                    it.y.coerceIn(-maxParallax, maxParallax),
                                )
                            }
                            return Offset.Zero
                        }
                    }
                }
            }
            // KMK <--
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodySmall,
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                // KMK -->
                LocalTopBarAlpha provides if (hasBackground) topBarAlpha else 1f,
                LocalBottomBarAlpha provides if (hasBackground) bottomBarAlpha else 1f,
                // KMK <--
            ) {
                // KMK -->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .let { if (parallaxConnection != null) it.nestedScroll(parallaxConnection) else it },
                ) {
                    if (hasBackground && backgroundPreferences != null) {
                        MihoriAppBackground(
                            preferences = backgroundPreferences,
                            parallaxOffset = { parallax.value },
                        )
                    }
                    MaterialTheme(
                        colorScheme = if (hasBackground) {
                            MaterialTheme.colorScheme.withBackgroundAlpha(cardOpacity)
                        } else {
                            MaterialTheme.colorScheme
                        },
                    ) {
                        content()
                    }
                }
                // KMK <--
            }
        }
    }
}

fun ComposeView.setComposeContent(
    content: @Composable () -> Unit,
) {
    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
    setContent {
        TachiyomiTheme {
            CompositionLocalProvider(
                LocalTextStyle provides MaterialTheme.typography.bodySmall,
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            ) {
                content()
            }
        }
    }
}

/**
 * Shows a popup menu on top of this view.
 *
 * @param menuRes menu items to inflate the menu with.
 * @param initMenu function to execute when the menu after is inflated.
 * @param onMenuItemClick function to execute when a menu item is clicked.
 */
inline fun View.popupMenu(
    @MenuRes menuRes: Int,
    noinline initMenu: (Menu.() -> Unit)? = null,
    noinline onMenuItemClick: MenuItem.() -> Unit,
): PopupMenu {
    val popup = PopupMenu(context, this, Gravity.NO_GRAVITY, R.attr.actionOverflowMenuStyle, 0)
    popup.menuInflater.inflate(menuRes, popup.menu)

    if (initMenu != null) {
        popup.menu.initMenu()
    }
    popup.setOnMenuItemClickListener {
        it.onMenuItemClick()
        true
    }

    popup.show()
    return popup
}

fun View?.isVisibleOnScreen(): Boolean {
    if (this == null) {
        return false
    }
    if (!this.isShown) {
        return false
    }
    val actualPosition = Rect()
    this.getGlobalVisibleRect(actualPosition)
    val screen =
        Rect(0, 0, Resources.getSystem().displayMetrics.widthPixels, Resources.getSystem().displayMetrics.heightPixels)
    return actualPosition.intersect(screen)
}
