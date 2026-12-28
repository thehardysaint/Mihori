package eu.kanade.presentation.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.AppBarTitle
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.history.components.HistoryItem
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.mihon.components.MihoriBadge
import eu.kanade.presentation.mihon.components.MihoriCard
import eu.kanade.presentation.mihon.components.MihoriChip
import eu.kanade.presentation.mihon.components.MihoriShapes
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.util.animateItemFastScroll
import eu.kanade.presentation.util.toDurationString
import eu.kanade.tachiyomi.ui.history.HistoryScreenModel
import eu.kanade.tachiyomi.ui.history.HistoryScreenModel.HistorySelectionOptions
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.history.service.HistoryPreferences
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.active
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.plus
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.LocalDate
import kotlin.time.DurationUnit
import kotlin.time.toDuration
import androidx.compose.foundation.lazy.grid.items as gridItems

@Composable
fun HistoryScreen(
    state: HistoryScreenModel.State,
    snackbarHostState: SnackbarHostState,
    onSearchQueryChange: (String?) -> Unit,
    onClickCover: (mangaId: Long) -> Unit,
    onClickResume: (mangaId: Long, chapterId: Long) -> Unit,
    onClickFavorite: (mangaId: Long) -> Unit,
    onDialogChange: (HistoryScreenModel.Dialog?) -> Unit,
    // KMK -->
    toggleSelectionMode: () -> Unit,
    onSelectAll: (Boolean) -> Unit,
    onInvertSelection: () -> Unit,
    onHistorySelected: (HistoryWithRelations, HistorySelectionOptions) -> Unit,
    onFilterClicked: () -> Unit,
    hasActiveFilters: Boolean,
    usePanoramaCover: Boolean,
    // KMK <--
    onClickStatistics: () -> Unit = {},
    // KMK <--
) {
    // KMK -->
    BackHandler(enabled = state.selectionMode, onBack = toggleSelectionMode)
    // KMK <--

    Scaffold(
        topBar = { scrollBehavior ->
            // KMK -->
            when {
                state.selectionMode -> HistorySelectionToolbar(
                    selectedCount = state.selection.size,
                    onCancelActionMode = toggleSelectionMode,
                    onClickSelectAll = { onSelectAll(true) },
                    onClickInvertSelection = onInvertSelection,
                    onClickClearHistory = { onDialogChange(HistoryScreenModel.Dialog.Delete(state.selected)) },
                )
                // KMK <--
                else -> SearchToolbar(
                    titleContent = { AppBarTitle(stringResource(MR.strings.history)) },
                    searchQuery = state.searchQuery,
                    onChangeSearchQuery = onSearchQueryChange,
                    actions = {
                        AppBarActions(
                            persistentListOf(
                                // KMK -->
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_filter),
                                    icon = Icons.Outlined.FilterList,
                                    iconTint = if (hasActiveFilters) MaterialTheme.colorScheme.active else LocalContentColor.current,
                                    onClick = onFilterClicked,
                                ),
                                // KMK <--
                                AppBar.Action(
                                    title = stringResource(MR.strings.pref_clear_history),
                                    // KMK -->
                                    icon = Icons.Outlined.Checklist,
                                    onClick = toggleSelectionMode,
                                    // KMK <--
                                ),
                            ),
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        state.list.let {
            // KMK -->
            if (state.isLoading) {
                // KMK <--
                LoadingScreen(Modifier.padding(contentPadding))
            } else if (it.isEmpty()) {
                val msg = if (!state.searchQuery.isNullOrEmpty()) {
                    MR.strings.no_results_found
                } else {
                    MR.strings.information_no_recent_manga
                }
                EmptyScreen(
                    stringRes = msg,
                    modifier = Modifier.padding(contentPadding),
                )
            } else {
                // KMK -->
                val uiModels = remember(state.list) { state.getUiModel() }
                // KMK <--
                HistoryScreenContent(
                    // KMK -->
                    state = state,
                    history = uiModels,
                    // KMK <--
                    contentPadding = contentPadding,
                    onClickCover = { history -> onClickCover(history.mangaId) },
                    onClickResume = { history -> onClickResume(history.mangaId, history.chapterId) },
                    onClickDelete = { item -> onDialogChange(HistoryScreenModel.Dialog.Delete(item)) },
                    onClickFavorite = { history -> onClickFavorite(history.mangaId) },
                    // KMK -->
                    selectionMode = state.selectionMode,
                    onHistorySelected = onHistorySelected,
                    usePanoramaCover = usePanoramaCover,
                    // KMK -->
                    onClickStatistics = onClickStatistics,
                    // KMK <--
                )
            }
        }
    }
}

@Composable
private fun HistoryScreenContent(
    // KMK -->
    state: HistoryScreenModel.State,

    history: List<HistoryUiModel>,
    contentPadding: PaddingValues,
    onClickCover: (HistoryWithRelations) -> Unit,
    onClickResume: (HistoryWithRelations) -> Unit,
    onClickDelete: (HistoryWithRelations) -> Unit,
    onClickFavorite: (HistoryWithRelations) -> Unit,
    // KMK -->
    selectionMode: Boolean,
    onHistorySelected: (HistoryWithRelations, HistorySelectionOptions) -> Unit,
    usePanoramaCover: Boolean,
    // KMK <--
    onClickStatistics: () -> Unit = {},
    // KMK <--
) {
    // KMK -->
    var gridMode by rememberSaveable { mutableStateOf(false) }
    val historyPreferences = remember { Injekt.get<HistoryPreferences>() }
    val filterUnfinishedManga by historyPreferences.filterUnfinishedManga.collectAsState()
    val filterUnfinishedChapter by historyPreferences.filterUnfinishedChapter.collectAsState()
    val filterNonLibraryManga by historyPreferences.filterNonLibraryManga.collectAsState()

    fun TriState.toggled(): TriState =
        if (this == TriState.ENABLED_IS) TriState.DISABLED else TriState.ENABLED_IS

    val entries = remember(history) {
        history.filterIsInstance<HistoryUiModel.Item>().map { it.item }
    }

    if (gridMode) {
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(120.dp),
            contentPadding = contentPadding + PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "history-stats") {
                HistoryStatsCard(entries = entries, onClick = onClickStatistics)
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "history-chips") {
                HistoryFilterChips(
                    filterUnfinishedManga = filterUnfinishedManga,
                    filterUnfinishedChapter = filterUnfinishedChapter,
                    filterNonLibraryManga = filterNonLibraryManga,
                    gridMode = gridMode,
                    onToggleGrid = { gridMode = !gridMode },
                    onToggleUnfinishedManga = {
                        historyPreferences.filterUnfinishedManga.set(filterUnfinishedManga.toggled())
                    },
                    onToggleUnfinishedChapter = {
                        historyPreferences.filterUnfinishedChapter.set(filterUnfinishedChapter.toggled())
                    },
                    onToggleNonLibrary = {
                        historyPreferences.filterNonLibraryManga.set(filterNonLibraryManga.toggled())
                    },
                )
            }
            gridItems(entries, key = { "history-grid-${it.id}-${it.chapterId}" }) { entry ->
                val isSelected = entry.chapterId in state.selection
                HistoryGridItem(
                    entry = entry,
                    selected = isSelected,
                    onClick = {
                        if (selectionMode) {
                            onHistorySelected(
                                entry,
                                HistorySelectionOptions(selected = !isSelected, fromLongPress = false),
                            )
                        } else {
                            onClickResume(entry)
                        }
                    },
                    onLongClick = {
                        onHistorySelected(
                            entry,
                            HistorySelectionOptions(selected = !isSelected, fromLongPress = true),
                        )
                    },
                    onFavorite = { onClickFavorite(entry) },
                )
            }
        }
        return
    }
    // KMK <--
    FastScrollLazyColumn(
        contentPadding = contentPadding,
    ) {
        // KMK -->
        item(key = "history-stats") {
            HistoryStatsCard(entries = entries, onClick = onClickStatistics)
        }
        item(key = "history-chips") {
            HistoryFilterChips(
                filterUnfinishedManga = filterUnfinishedManga,
                filterUnfinishedChapter = filterUnfinishedChapter,
                filterNonLibraryManga = filterNonLibraryManga,
                gridMode = gridMode,
                onToggleGrid = { gridMode = !gridMode },
                onToggleUnfinishedManga = {
                    historyPreferences.filterUnfinishedManga.set(filterUnfinishedManga.toggled())
                },
                onToggleUnfinishedChapter = {
                    historyPreferences.filterUnfinishedChapter.set(filterUnfinishedChapter.toggled())
                },
                onToggleNonLibrary = {
                    historyPreferences.filterNonLibraryManga.set(filterNonLibraryManga.toggled())
                },
            )
        }
        // KMK <--
        // KMK -->
        history.forEach { item ->
            when (item) {
                is HistoryUiModel.Header -> {
                    stickyHeader(
                        key = "history-${item.hashCode()}",
                        contentType = "header",
                    ) {
                        ListGroupHeader(
                            modifier = Modifier.animateItemFastScroll()
                                .background(MaterialTheme.colorScheme.background),
                            text = relativeDateText(item.date),
                        )
                    }
                }
                is HistoryUiModel.Item -> {
                    item(
                        key = "history-${item.hashCode()}",
                        contentType = "item",
                    ) {
                        // KMK <--
                        val value = item.item
                        // KMK -->
                        val isSelected = remember(state.selection) { value.chapterId in state.selection }
                        // KMK <--
                        HistoryItem(
                            modifier = Modifier.animateItemFastScroll(),
                            history = value,
                            onClickCover = { onClickCover(value) },
                            // KMK -->
                            onClick = {
                                when {
                                    selectionMode -> onHistorySelected(
                                        item.item,
                                        HistorySelectionOptions(
                                            selected = !isSelected,
                                            fromLongPress = false,
                                        ),
                                    )
                                    else -> onClickResume(value)
                                }
                            },
                            onLongClick = {
                                onHistorySelected(
                                    item.item,
                                    HistorySelectionOptions(
                                        selected = !isSelected,
                                        fromLongPress = true,
                                    ),
                                )
                            },
                            // KMK <--
                            onClickDelete = { onClickDelete(value) },
                            onClickFavorite = { onClickFavorite(value) },
                            // KMK -->
                            selected = isSelected,
                            readProgress = value.lastPageRead
                                .takeIf { !value.read && it > 0L }
                                ?.let {
                                    stringResource(
                                        MR.strings.chapter_progress,
                                        it + 1,
                                    )
                                },
                            hasUnread = value.unreadCount > 0,
                            usePanoramaCover = usePanoramaCover,
                            // KMK <--
                        )
                    }
                }
            }
            // KMK <--
        }
    }
}

sealed interface HistoryUiModel {
    data class Header(val date: LocalDate) : HistoryUiModel
    // KMK -->
    data class Item(val item: HistoryWithRelations) : HistoryUiModel
    // KMK <--
}

// KMK -->
@Composable
private fun HistorySelectionToolbar(
    selectedCount: Int,
    onCancelActionMode: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
    onClickClearHistory: () -> Unit,
) {
    AppBar(
        titleContent = { Text(text = "$selectedCount") },
        actions = {
            AppBarActions(
                persistentListOf(
                    AppBar.Action(
                        title = stringResource(MR.strings.action_select_all),
                        icon = Icons.Outlined.SelectAll,
                        onClick = onClickSelectAll,
                    ),
                    AppBar.Action(
                        title = stringResource(MR.strings.action_select_inverse),
                        icon = Icons.Outlined.FlipToBack,
                        onClick = onClickInvertSelection,
                    ),
                    AppBar.Action(
                        title = stringResource(MR.strings.pref_clear_history),
                        icon = Icons.Outlined.DeleteSweep,
                        onClick = onClickClearHistory,
                        enabled = selectedCount > 0,
                    ),
                ),
            )
        },
        isActionMode = true,
        onCancelActionMode = onCancelActionMode,
    )
}
// KMK <--

@PreviewLightDark
@Composable
internal fun HistoryScreenPreviews(
    @PreviewParameter(HistoryScreenModelStateProvider::class)
    historyState: HistoryScreenModel.State,
) {
    TachiyomiPreviewTheme {
        HistoryScreen(
            state = historyState,
            snackbarHostState = SnackbarHostState(),
            onSearchQueryChange = {},
            onClickCover = {},
            onClickResume = { _, _ -> run {} },
            onDialogChange = {},
            onClickFavorite = {},
            // KMK -->
            toggleSelectionMode = {},
            onSelectAll = {},
            onInvertSelection = {},
            onHistorySelected = { _, _ -> },
            onFilterClicked = {},
            hasActiveFilters = true,
            usePanoramaCover = true,
            // KMK <--
        )
    }
}

// KMK -->
@Composable
private fun HistoryStatsCard(
    entries: List<HistoryWithRelations>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val totalMs = remember(entries) { entries.sumOf { it.readDuration } }
    val durationText = remember(totalMs) {
        totalMs.toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = "0")
    }
    val dates = remember(entries) {
        entries.mapNotNull { entry ->
            entry.readAt?.let {
                java.time.Instant.ofEpochMilli(it.time).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            }
        }.toSet()
    }
    var streak = 0
    var cursor = LocalDate.now()
    if (cursor !in dates) cursor = cursor.minusDays(1)
    while (cursor in dates) {
        streak++
        cursor = cursor.minusDays(1)
    }
    val latestCover = entries.firstOrNull()?.coverData

    MihoriCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick),
    ) {
        Box {
            if (latestCover != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(latestCover).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .blur(14.dp)
                        .alpha(0.55f),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                    MaterialTheme.colorScheme.surfaceContainer,
                                ),
                            ),
                        ),
                )
            }
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(MR.strings.label_stats),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (streak > 0) {
                        MihoriBadge(count = streak, accent = true)
                    }
                }
                if (streak > 0) {
                    Text(
                        text = stringResource(KMR.strings.stats_streak, streak),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = durationText,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(MR.strings.label_read_duration),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${dates.size} ${stringResource(KMR.strings.stats_active_days)} · " +
                        "${entries.size} ${stringResource(KMR.strings.stats_sessions)} · " +
                        "${entries.map { it.mangaId }.distinct().size} ${stringResource(KMR.strings.stats_works)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun HistoryFilterChips(
    filterUnfinishedManga: TriState,
    filterUnfinishedChapter: TriState,
    filterNonLibraryManga: TriState,
    gridMode: Boolean,
    onToggleGrid: () -> Unit,
    onToggleUnfinishedManga: () -> Unit,
    onToggleUnfinishedChapter: () -> Unit,
    onToggleNonLibrary: () -> Unit,
) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "chip-grid") {
            MihoriChip(
                label = stringResource(
                    if (gridMode) MR.strings.action_display_list else MR.strings.action_display_grid,
                ),
                selected = gridMode,
                onClick = onToggleGrid,
            )
        }
        item(key = "chip-unfinished-manga") {
            MihoriChip(
                label = stringResource(KMR.strings.action_filter_unfinished_manga),
                selected = filterUnfinishedManga != TriState.DISABLED,
                onClick = onToggleUnfinishedManga,
            )
        }
        item(key = "chip-unfinished-chapter") {
            MihoriChip(
                label = stringResource(KMR.strings.action_filter_unfinished_chapter),
                selected = filterUnfinishedChapter != TriState.DISABLED,
                onClick = onToggleUnfinishedChapter,
            )
        }
        item(key = "chip-non-library") {
            MihoriChip(
                label = stringResource(KMR.strings.action_filter_non_library_entries),
                selected = filterNonLibraryManga != TriState.DISABLED,
                onClick = onToggleNonLibrary,
            )
        }
    }
}

@Composable
private fun HistoryGridItem(
    entry: HistoryWithRelations,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavorite: () -> Unit,
) {
    Column {
        Box {
            MangaCover.Book(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .combinedClickable(onClick = onClick, onLongClick = onLongClick),
                data = entry.coverData,
                shape = MihoriShapes.Tile,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color(0xAA000000),
                            ),
                        ),
                    ),
            )
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
            IconButton(
                onClick = onFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(36.dp)
                    .clip(MihoriShapes.Pill)
                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f)),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(MR.strings.add_to_library),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (entry.unreadCount > 0) {
                Icon(
                    imageVector = Icons.Filled.Circle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(8.dp),
                )
            }
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(MaterialTheme.colorScheme.onSurface),
            )
        }
    }
}
// KMK <--
