package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.domain.source.service.SourceOrder
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import tachiyomi.domain.source.service.SourceManager
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

private val ROW_HEIGHT = 64.dp

/**
 * Reorders every visible source, by dragging a row or with the arrows.
 * The saved order also sets search priority.
 */
class SourceOrderScreen : Screen() {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val preferences = remember { Injekt.get<SourcePreferences>() }
        val sourceManager = remember { Injekt.get<SourceManager>() }
        val allSources = remember { sourceManager.getVisibleSources() }

        var ordered by remember {
            mutableStateOf(SourceOrder.apply(allSources, preferences.sourceOrder.get()) { it.id })
        }

        // KMK -->
        var sortMode by remember {
            mutableStateOf(if (preferences.useManualSourceOrder.get()) 0 else 1)
        }
        // KMK <--

        LaunchedEffect(ordered) {
            preferences.sourceOrder.set(SourceOrder.encode(ordered.map { it.id }))
        }

        fun move(from: Int, to: Int) {
            if (to !in ordered.indices) return
            ordered = ordered.toMutableList().apply { add(to, removeAt(from)) }
        }

        // Drag-and-drop state. Rows have a fixed height so swaps can be computed from the offset.
        val rowHeightPx = with(LocalDensity.current) { ROW_HEIGHT.toPx() }
        var draggedIndex by remember { mutableStateOf<Int?>(null) }
        var dragOffset by remember { mutableFloatStateOf(0f) }
        val currentDragged by rememberUpdatedState(draggedIndex)

        Scaffold(
            topBar = {
                AppBar(
                    title = stringResource(KMR.strings.pref_source_order),
                    navigateUp = navigator::pop,
                    actions = {
                        TextButton(
                            onClick = { ordered = allSources.sortedBy { it.name.lowercase() } },
                        ) {
                            Text(text = stringResource(KMR.strings.source_order_reset))
                        }
                        // KMK -->
                        androidx.compose.material3.Button(
                            onClick = { navigator.pop() },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onSurface,
                                contentColor = MaterialTheme.colorScheme.surface,
                            ),
                            shape = androidx.compose.foundation.shape.CircleShape,
                        ) {
                            Text(text = stringResource(KMR.strings.source_order_done))
                        }
                        // KMK <--
                    },
                )
            },
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            ) {
                // KMK -->
                item(key = "source-order-sort") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = stringResource(KMR.strings.source_order_sort_by),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                stringResource(KMR.strings.source_order_manual),
                                stringResource(KMR.strings.source_order_az),
                                stringResource(tachiyomi.i18n.MR.strings.last_used_source),
                            ).forEachIndexed { mode, label ->
                                val selected = sortMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                androidx.compose.ui.graphics.Color.Transparent
                                            },
                                        )
                                        .clickable {
                                            sortMode = mode
                                            preferences.useManualSourceOrder.set(mode == 0)
                                            ordered = when (mode) {
                                                0 -> SourceOrder.apply(allSources, preferences.sourceOrder.get()) { it.id }
                                                1 -> allSources.sortedBy { it.name.lowercase() }
                                                else -> {
                                                    val lastUsedId = preferences.lastUsedSource.get()
                                                    allSources.sortedWith(
                                                        compareByDescending<eu.kanade.tachiyomi.source.Source> { it.id == lastUsedId }
                                                            .thenBy { it.name.lowercase() },
                                                    )
                                                }
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.surface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                // KMK <--
                itemsIndexed(ordered, key = { _, source -> source.id }) { index, source ->
                    val latestIndex by rememberUpdatedState(index)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ROW_HEIGHT)
                            // KMK -->
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            // KMK <--
                            .zIndex(if (index == draggedIndex) 1f else 0f)
                            .graphicsLayer { translationY = if (index == draggedIndex) dragOffset else 0f }
                            .pointerInput(Unit) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        // KMK -->
                                        if (sortMode == 0) {
                                            draggedIndex = latestIndex
                                            dragOffset = 0f
                                        }
                                        // KMK <--
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                        val from = currentDragged ?: return@detectDragGesturesAfterLongPress
                                        when {
                                            dragOffset > rowHeightPx / 2 && from < ordered.lastIndex -> {
                                                move(from, from + 1)
                                                draggedIndex = from + 1
                                                dragOffset -= rowHeightPx
                                            }
                                            dragOffset < -rowHeightPx / 2 && from > 0 -> {
                                                move(from, from - 1)
                                                draggedIndex = from - 1
                                                dragOffset += rowHeightPx
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggedIndex = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggedIndex = null
                                        dragOffset = 0f
                                    },
                                )
                            }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // KMK -->
                        Icon(
                            imageVector = Icons.Outlined.DragHandle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = source.name.take(2).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        // KMK <--
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = source.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (source.lang.isNotBlank()) {
                                Text(
                                    text = source.lang,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { move(index, index - 1) }, enabled = index > 0) {
                            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = null)
                        }
                        IconButton(onClick = { move(index, index + 1) }, enabled = index < ordered.lastIndex) {
                            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}
