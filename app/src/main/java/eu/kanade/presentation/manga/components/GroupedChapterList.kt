package eu.kanade.presentation.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.util.animateItemFastScroll
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.ui.manga.ChapterList
import tachiyomi.domain.chapter.model.Chapter
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

// KMK -->
internal sealed interface GroupedChapterRow {
    data class Missing(val count: Int, val key: String) : GroupedChapterRow
    data class Group(
        val key: String,
        val number: Double?,
        val entries: List<ChapterList.Item>,
    ) : GroupedChapterRow
}

/**
 * Groups chapter items by chapter number for presentation only. The underlying chapter list,
 * filtering, sorting and merged-source dedupe are untouched. Unrecognized chapter numbers
 * (`< 0`, as used by the dedupe logic) always stay in their own group.
 */
internal fun buildGroupedChapterRows(items: List<ChapterList>): List<GroupedChapterRow> {
    val rows = mutableListOf<GroupedChapterRow>()
    val groupsByKey = LinkedHashMap<String, MutableList<ChapterList.Item>>()
    val groupRowByKey = HashMap<String, GroupedChapterRow.Group>()

    for (item in items) {
        when (item) {
            is ChapterList.MissingCount -> {
                rows += GroupedChapterRow.Missing(
                    count = item.count,
                    key = "missing-count-${item.hashCode()}",
                )
            }
            is ChapterList.Item -> {
                val number = item.chapter.chapterNumber
                val key = if (number >= 0) "group-$number" else "group-id-${item.chapter.id}"
                val entries = groupsByKey.getOrPut(key) {
                    val row = GroupedChapterRow.Group(
                        key = key,
                        number = number.takeIf { it >= 0 },
                        entries = emptyList(),
                    )
                    groupRowByKey[key] = row
                    rows += row
                    mutableListOf()
                }
                entries += item
            }
        }
    }

    if (groupsByKey.isEmpty()) return rows
    return rows.map { row ->
        if (row is GroupedChapterRow.Group) {
            row.copy(entries = groupsByKey[row.key].orEmpty())
        } else {
            row
        }
    }
}

/** The entry opened by default for a group: lowest chapter priority (merged references), else first. */
internal fun preferredEntry(
    group: GroupedChapterRow.Group,
    priorityByMangaId: Map<Long, Int>,
): ChapterList.Item = group.entries.minByOrNull { entry ->
    priorityByMangaId[entry.chapter.mangaId] ?: Int.MAX_VALUE
} ?: group.entries.first()

internal fun LazyListScope.groupedChapterItems(
    rows: List<GroupedChapterRow>,
    expandedGroupKeys: Set<String>,
    onToggleGroupExpanded: (String) -> Unit,
    priorityByMangaId: Map<Long, Int>,
    sourceNameForMangaId: (Long) -> String?,
    manga: Manga,
    isAnyChapterSelected: Boolean,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    alwaysShowReadingProgress: Boolean,
    onChapterClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    onChapterSelected: (ChapterList.Item, Boolean, Boolean) -> Unit,
    onChapterSwipe: (ChapterList.Item, LibraryPreferences.ChapterSwipeAction) -> Unit,
) {
    items(
        items = rows,
        key = {
            when (it) {
                is GroupedChapterRow.Missing -> it.key
                is GroupedChapterRow.Group -> it.key
            }
        },
        contentType = { "grouped_chapter" },
    ) { row ->
        when (row) {
            is GroupedChapterRow.Missing -> {
                MissingChapterCountListItem(count = row.count)
            }
            is GroupedChapterRow.Group -> {
                if (row.entries.size == 1) {
                    ChapterEntryItem(
                        item = row.entries.first(),
                        manga = manga,
                        isAnyChapterSelected = isAnyChapterSelected,
                        chapterSwipeStartAction = chapterSwipeStartAction,
                        chapterSwipeEndAction = chapterSwipeEndAction,
                        alwaysShowReadingProgress = alwaysShowReadingProgress,
                        onChapterClicked = onChapterClicked,
                        onDownloadChapter = onDownloadChapter,
                        onChapterSelected = onChapterSelected,
                        onChapterSwipe = onChapterSwipe,
                        modifier = Modifier.animateItemFastScroll(),
                    )
                } else {
                    GroupedChapterGroup(
                        group = row,
                        preferred = preferredEntry(row, priorityByMangaId),
                        expanded = row.key in expandedGroupKeys,
                        onToggleExpanded = { onToggleGroupExpanded(row.key) },
                        sourceNameForMangaId = sourceNameForMangaId,
                        manga = manga,
                        isAnyChapterSelected = isAnyChapterSelected,
                        chapterSwipeStartAction = chapterSwipeStartAction,
                        chapterSwipeEndAction = chapterSwipeEndAction,
                        alwaysShowReadingProgress = alwaysShowReadingProgress,
                        onChapterClicked = onChapterClicked,
                        onDownloadChapter = onDownloadChapter,
                        onChapterSelected = onChapterSelected,
                        onChapterSwipe = onChapterSwipe,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupedChapterGroup(
    group: GroupedChapterRow.Group,
    preferred: ChapterList.Item,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    sourceNameForMangaId: (Long) -> String?,
    manga: Manga,
    isAnyChapterSelected: Boolean,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    alwaysShowReadingProgress: Boolean,
    onChapterClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    onChapterSelected: (ChapterList.Item, Boolean, Boolean) -> Unit,
    onChapterSwipe: (ChapterList.Item, LibraryPreferences.ChapterSwipeAction) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val preferredLabel = sourceNameForMangaId(preferred.chapter.mangaId)
        ?: preferred.chapter.scanlator
        ?: ""
    val anyUnread = group.entries.any { !it.chapter.read }
    val anySelected = group.entries.any { it.selected }

    Column(modifier = Modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        when {
                            anySelected -> group.entries.forEach { entry ->
                                if (entry.selected) onChapterSelected(entry, false, false)
                            }
                            isAnyChapterSelected -> group.entries.forEach { entry ->
                                if (!entry.selected) onChapterSelected(entry, true, false)
                            }
                            else -> onChapterClicked(preferred.chapter)
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        group.entries.forEach { entry ->
                            if (!entry.selected) onChapterSelected(entry, true, true)
                        }
                    },
                )
                .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (anyUnread) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        // KMK -->
                        .background(MaterialTheme.colorScheme.onSurface),
                    // KMK <--
                )
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (manga.displayMode == Manga.CHAPTER_DISPLAY_NUMBER && group.number != null) {
                        stringResource(MR.strings.display_mode_chapter, formatChapterNumber(group.number))
                    } else {
                        preferred.chapter.name
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (!anyUnread && !group.entries.any { it.chapter.lastPageRead > 0 }) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        tachiyomi.i18n.kmk.KMR.strings.group_sources_opens,
                        group.entries.size,
                        preferredLabel,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    group.entries.take(3).forEach { entry ->
                        val label = sourceNameForMangaId(entry.chapter.mangaId)
                            ?: entry.chapter.scanlator?.takeIf { it.isNotBlank() }
                            ?: return@forEach
                        MihoriSourcePill(text = label, preferred = entry.chapter.id == preferred.chapter.id)
                    }
                    if (group.entries.size > 3) {
                        MihoriSourcePill(text = "+${group.entries.size - 3}")
                    }
                }
            }
            if (onDownloadChapter != null) {
                ChapterDownloadIndicator(
                    enabled = !isAnyChapterSelected,
                    downloadStateProvider = { preferred.downloadState },
                    downloadProgressProvider = { preferred.downloadProgress },
                    onClick = { onDownloadChapter(listOf(preferred), it) },
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .combinedClickable(onClick = onToggleExpanded, onLongClick = onToggleExpanded),
            )
        }

        if (expanded) {
            group.entries.forEach { entry ->
                ChapterEntryItem(
                    item = entry,
                    manga = manga,
                    isAnyChapterSelected = isAnyChapterSelected,
                    chapterSwipeStartAction = chapterSwipeStartAction,
                    chapterSwipeEndAction = chapterSwipeEndAction,
                    alwaysShowReadingProgress = alwaysShowReadingProgress,
                    onChapterClicked = onChapterClicked,
                    onDownloadChapter = onDownloadChapter,
                    onChapterSelected = onChapterSelected,
                    onChapterSwipe = onChapterSwipe,
                    // KMK -->
                    // Keep the original chapter row (title/scanlator/source) so expanded
                    // duplicates look identical to the classic list; the source is already
                    // named by the group header above.
                    titleOverride = null,
                    sourceNameOverride = sourceNameForMangaId(entry.chapter.mangaId),
                    // KMK <--
                    modifier = Modifier.padding(start = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun MihoriSourcePill(text: String, preferred: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                // KMK -->
                if (preferred) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                } else {
                    // KMK <--
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (preferred) {
                // KMK -->
                MaterialTheme.colorScheme.onSurface
                // KMK <--
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun ChapterEntryItem(
    item: ChapterList.Item,
    manga: Manga,
    isAnyChapterSelected: Boolean,
    chapterSwipeStartAction: LibraryPreferences.ChapterSwipeAction,
    chapterSwipeEndAction: LibraryPreferences.ChapterSwipeAction,
    alwaysShowReadingProgress: Boolean,
    onChapterClicked: (Chapter) -> Unit,
    onDownloadChapter: ((List<ChapterList.Item>, ChapterDownloadAction) -> Unit)?,
    onChapterSelected: (ChapterList.Item, Boolean, Boolean) -> Unit,
    onChapterSwipe: (ChapterList.Item, LibraryPreferences.ChapterSwipeAction) -> Unit,
    titleOverride: String? = null,
    // KMK -->
    sourceNameOverride: String? = null,
    // KMK <--
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    MangaChapterListItem(
        modifier = modifier,
        title = titleOverride ?: if (manga.displayMode == Manga.CHAPTER_DISPLAY_NUMBER) {
            stringResource(
                MR.strings.display_mode_chapter,
                formatChapterNumber(item.chapter.chapterNumber),
            )
        } else {
            item.chapter.name
        },
        date = item.chapter.dateUpload
            .takeIf { it > 0L }
            ?.let { relativeDateText(item.chapter.dateUpload) },
        readProgress = item.chapter.lastPageRead
            .takeIf { (!item.chapter.read || alwaysShowReadingProgress) && it > 0L }
            ?.let { stringResource(MR.strings.chapter_progress, it + 1) },
        scanlator = item.chapter.scanlator.takeIf { !it.isNullOrBlank() && item.showScanlator },
        // KMK -->
        sourceName = sourceNameOverride ?: item.sourceName,
        // KMK <--
        read = item.chapter.read,
        bookmark = item.chapter.bookmark,
        selected = item.selected,
        downloadIndicatorEnabled = !isAnyChapterSelected,
        downloadStateProvider = { item.downloadState },
        downloadProgressProvider = { item.downloadProgress },
        chapterSwipeStartAction = chapterSwipeStartAction,
        chapterSwipeEndAction = chapterSwipeEndAction,
        onLongClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onChapterSelected(item, !item.selected, true)
        },
        onClick = {
            when {
                item.selected -> onChapterSelected(item, false, false)
                isAnyChapterSelected -> onChapterSelected(item, true, false)
                else -> onChapterClicked(item.chapter)
            }
        },
        onDownloadClick = if (onDownloadChapter != null) {
            { onDownloadChapter(listOf(item), it) }
        } else {
            null
        },
        onChapterSwipe = { onChapterSwipe(item, it) },
    )
}

/**
 * Scrolls to the group for [targetNumber] (exact, else nearest below, else first).
 * The starting index only needs to be approximate: the position is corrected using the
 * keys of the items that end up visible, so header-item counts don't need to be exact.
 */
internal suspend fun LazyListState.scrollToGroupedChapter(
    rows: List<GroupedChapterRow>,
    targetNumber: Double,
    estimatedIndex: Int,
) {
    val groups = rows.filterIsInstance<GroupedChapterRow.Group>()
    if (groups.isEmpty()) return
    val target = groups.firstOrNull { it.number == targetNumber }
        ?: groups.filter { it.number != null && it.number <= targetNumber }.maxByOrNull { it.number!! }
        ?: groups.first()
    val targetPos = rows.indexOf(target)
    if (targetPos < 0) return

    var index = estimatedIndex.coerceAtLeast(0)
    repeat(4) {
        val total = layoutInfo.totalItemsCount
        if (total == 0) return
        scrollToItem(index.coerceIn(0, total - 1))
        val visible = layoutInfo.visibleItemsInfo
        val hit = visible.firstOrNull { it.key == target.key }
        if (hit != null) {
            animateScrollToItem(hit.index)
            return
        }
        val anchor = visible.firstOrNull { info ->
            rows.any { row ->
                when (row) {
                    is GroupedChapterRow.Group -> row.key == info.key
                    is GroupedChapterRow.Missing -> row.key == info.key
                }
            }
        } ?: return
        val anchorPos = rows.indexOfFirst { row ->
            when (row) {
                is GroupedChapterRow.Group -> row.key == anchor.key
                is GroupedChapterRow.Missing -> row.key == anchor.key
            }
        }
        if (anchorPos < 0) return
        val delta = targetPos - anchorPos
        if (delta == 0) return
        index = (anchor.index + delta).coerceIn(0, total - 1)
    }
    animateScrollToItem(index.coerceIn(0, (layoutInfo.totalItemsCount - 1).coerceAtLeast(0)))
}
// KMK <--
