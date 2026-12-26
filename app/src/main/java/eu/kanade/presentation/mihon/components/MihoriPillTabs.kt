package eu.kanade.presentation.mihon.components

// KMK -->
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.icerock.moko.resources.StringResource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.presentation.core.i18n.stringResource

data class MihoriPillTab(
    val label: String,
    val count: Int? = null,
)

/** Scrollable pill tab row with an animated selection pill and count badges. */
@Composable
fun MihoriPillTabs(
    tabs: ImmutableList<MihoriPillTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex) {
        if (selectedIndex in tabs.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .let { if (hazeState != null) it.hazeEffect(hazeState, rememberMihoriFrost(mihoriBarTint(0.75f), 12.dp)) else it }
            .padding(contentPadding),
    ) {
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            itemsIndexed(tabs, key = { index, tab -> "${tab.label}-$index" }) { index, tab ->
                val selected = index == selectedIndex
                val background by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    animationSpec = MihoriMotion.colorTween(180),
                    label = "pillBackground",
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = MihoriMotion.colorTween(180),
                    label = "pillText",
                )
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(MihoriShapes.Pill)
                        .background(background)
                        .semantics { this.selected = selected }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.TextButton(
                        onClick = { onSelect(index) },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.height(40.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (tab.count != null) {
                                MihoriBadge(count = tab.count, selected = selected)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Convenience overload for string resources. */
@Composable
fun MihoriPillTabs(
    labels: ImmutableList<StringResource>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    badges: Map<Int, Int> = emptyMap(),
) {
    MihoriPillTabs(
        tabs = labels.mapIndexed { index, res ->
            MihoriPillTab(stringResource(res), badges[index]?.takeIf { it > 0 })
        }.toImmutableList(),
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        hazeState = hazeState,
    )
}
// KMK <--
