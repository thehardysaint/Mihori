package eu.kanade.presentation.mihon.components

// KMK -->
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import eu.kanade.tachiyomi.R
import tachiyomi.presentation.core.components.material.LocalBottomBarAlpha
import tachiyomi.presentation.core.components.material.withBarAlpha

data class MihoriNavItem(
    val key: String,
    val label: String,
    val icon: @Composable (Boolean) -> Unit,
    val badge: Int? = null,
    val badgeDescription: String? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * Bottom bar with an animated selection pill and optional labels. Uses the same frosted
 * material as the details screen and honors the custom app background alpha.
 */
@Composable
fun MihoriNavigationBar(
    items: List<MihoriNavItem>,
    selectedKey: String,
    showLabels: Boolean,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    windowInsets: WindowInsets = NavigationBarDefaults.windowInsets,
    profileAvatar: (@Composable () -> Unit)? = null,
) {
    val alpha = LocalBottomBarAlpha.current
    val containerColor = NavigationBarDefaults.containerColor.withBarAlpha(alpha)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(windowInsets)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = containerColor,
            shape = MihoriShapes.Pill,
            modifier = Modifier
                .weight(1f)
                .height(if (showLabels) 64.dp else 56.dp)
                .let { if (hazeState != null) it.hazeEffect(hazeState, rememberMihoriFrost(containerColor.copy(alpha = 0.82f), 20.dp)) else it },
            tonalElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .selectableGroup(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.filter { it.enabled }.forEach { item ->
                    MihoriNavBarItem(
                        item = item,
                        selected = item.key == selectedKey,
                        showLabel = showLabels,
                    )
                }
            }
        }
        profileAvatar?.invoke()
    }
}

/**
 * Circular profile avatar for the far-right of the floating navigation bar.
 * Loads the latest-read manga cover when available, otherwise the Mihori glyph.
 */
@Composable
fun MihoriProfileAvatar(
    coverData: Any?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (coverData != null) {
            AsyncImage(
                model = coverData,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_mihori),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun RowScope.MihoriNavBarItem(
    item: MihoriNavItem,
    selected: Boolean,
    showLabel: Boolean,
) {
    val selection by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = MihoriMotion.Selection,
        label = "navSelection",
    )
    val indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f * selection)

    Column(
        modifier = Modifier
            .weight(1f)
            .semantics {
                this.selected = selected
                if (item.badgeDescription != null) this.contentDescription = item.badgeDescription
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.material3.TextButton(
            onClick = item.onClick,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp),
            modifier = Modifier.height(if (showLabel) 44.dp else 48.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(MihoriShapes.Pill)
                    .background(indicatorColor)
                    .size(width = 56.dp, height = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                BadgedBox(
                    badge = {
                        if (item.badge != null && item.badge > 0) {
                            MihoriBadge(count = item.badge, accent = true)
                        }
                    },
                ) {
                    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        item.icon(selected)
                    }
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Tablet / landscape rail with the same selection pill language and background alpha. */
@Composable
fun MihoriNavigationRail(
    items: List<MihoriNavItem>,
    selectedKey: String,
    showLabels: Boolean,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    windowInsets: WindowInsets = NavigationRailDefaults.windowInsets,
) {
    val alpha = LocalBottomBarAlpha.current
    val containerColor = NavigationRailDefaults.ContainerColor.withBarAlpha(alpha)

    Surface(
        color = containerColor,
        modifier = modifier
            .fillMaxHeight()
            .let { if (hazeState != null) it.hazeEffect(hazeState, rememberMihoriFrost(containerColor.copy(alpha = 0.82f), 20.dp)) else it },
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .windowInsetsPadding(windowInsets)
                .widthIn(min = 80.dp)
                .padding(horizontal = 8.dp, vertical = 16.dp)
                .selectableGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.filter { it.enabled }.forEach { item ->
                MihoriRailItem(
                    item = item,
                    selected = item.key == selectedKey,
                    showLabel = showLabels,
                )
            }
        }
    }
}

@Composable
private fun MihoriRailItem(
    item: MihoriNavItem,
    selected: Boolean,
    showLabel: Boolean,
) {
    val selection by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = MihoriMotion.Selection,
        label = "railSelection",
    )
    Column(
        modifier = Modifier
            .clip(MihoriShapes.Tile)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f * selection))
            .semantics {
                this.selected = selected
                if (item.badgeDescription != null) this.contentDescription = item.badgeDescription
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        androidx.compose.material3.TextButton(
            onClick = item.onClick,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
            BadgedBox(
                badge = {
                    if (item.badge != null && item.badge > 0) {
                        MihoriBadge(count = item.badge, accent = true)
                    }
                },
            ) {
                Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    item.icon(selected)
                }
            }
        }
        if (showLabel) {
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Shared top bar shell with frosted background and the custom background alpha. */
@Composable
fun MihoriTopBar(
    title: String,
    modifier: Modifier = Modifier,
    count: Int? = null,
    hazeState: HazeState? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val alpha = tachiyomi.presentation.core.components.material.LocalTopBarAlpha.current
    val tint = MaterialTheme.colorScheme.surface.copy(alpha = alpha)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(tint)
            .let { if (hazeState != null) it.hazeEffect(hazeState, rememberMihoriFrost(tint.copy(alpha = 0.7f))) else it }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigationIcon != null) navigationIcon()
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (count != null) MihoriBadge(count = count)
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}
// KMK <--
