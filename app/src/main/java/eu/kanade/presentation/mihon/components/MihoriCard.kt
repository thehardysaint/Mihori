package eu.kanade.presentation.mihon.components

// KMK -->
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.icerock.moko.resources.StringResource
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

/** Soft rounded card with optional frosted glass when artwork/background sits behind it. */
@Composable
fun MihoriCard(
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MihoriShapes.Card)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .let {
                if (hazeState != null) {
                    it.hazeEffect(hazeState, rememberMihoriFrost(mihoriBarTint(0.65f)))
                } else {
                    it
                }
            },
    ) {
        content()
    }
}

/** Friendly empty state used by redesigned tabs. */
@Composable
fun MihoriEmptyState(
    icon: ImageVector,
    title: StringResource,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: StringResource? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(MihoriShapes.Card)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        subtitle?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onAction) {
                Text(stringResource(actionLabel))
            }
        }
    }
}

/** Small rounded badge with a short label (e.g. "18+", "Error"). */
@Composable
fun MihoriLabelBadge(
    label: String,
    modifier: Modifier = Modifier,
    error: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(MihoriShapes.Pill)
            .background(
                if (error) {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                } else {
                    MaterialTheme.colorScheme.error.copy(alpha = 0.18f)
                },
            )
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (error) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.error,
        )
    }
}

/** Small icon badge used on cover corners. */
@Composable
fun MihoriIconBadge(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    error: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(MihoriShapes.Pill)
            .background(
                if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainer,
            )
            .padding(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = if (error) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurface,
        )
    }
}
// KMK <--
