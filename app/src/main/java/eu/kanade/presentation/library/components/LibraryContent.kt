package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import eu.kanade.core.preference.PreferenceMutableState
import eu.kanade.tachiyomi.ui.library.LibraryItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Duration.Companion.seconds

@Composable
fun LibraryContent(
    categories: List<Category>,
    // KMK -->
    activeCategoryIndex: Int,
    // KMK <--
    searchQuery: String?,
    selection: Set<Long>,
    contentPadding: PaddingValues,
    currentPage: Int,
    hasActiveFilters: Boolean,
    showPageTabs: Boolean,
    onChangeCurrentPage: (Int) -> Unit,
    onClickManga: (Long) -> Unit,
    onContinueReadingClicked: ((LibraryManga) -> Unit)?,
    onToggleSelection: (Category, LibraryManga) -> Unit,
    onToggleRangeSelection: (Category, LibraryManga) -> Unit,
    onRefresh: () -> Boolean,
    onGlobalSearchClicked: () -> Unit,
    getItemCountForCategory: (Category) -> Int?,
    getDisplayMode: (Int) -> PreferenceMutableState<LibraryDisplayMode>,
    getColumnsForOrientation: (Boolean) -> PreferenceMutableState<Int>,
    getItemsForCategory: (Category) -> List<LibraryItem>,
    // KMK -->
    continueReading: List<tachiyomi.domain.history.model.HistoryWithRelations> = emptyList(),
    filterDownloaded: tachiyomi.core.common.preference.TriState = tachiyomi.core.common.preference.TriState.DISABLED,
    filterUnread: tachiyomi.core.common.preference.TriState = tachiyomi.core.common.preference.TriState.DISABLED,
    filterStarted: tachiyomi.core.common.preference.TriState = tachiyomi.core.common.preference.TriState.DISABLED,
    filterCompleted: tachiyomi.core.common.preference.TriState = tachiyomi.core.common.preference.TriState.DISABLED,
    downloadedOnly: Boolean = false,
    onQuickFilterClick: (eu.kanade.tachiyomi.ui.library.LibraryScreenModel.QuickFilter) -> Unit = {},
    sortLabel: String? = null,
    onSortClick: () -> Unit = {},
    titleOnCover: Boolean = true,
    // KMK <--
) {
    Column(
        modifier = Modifier.padding(
            top = contentPadding.calculateTopPadding(),
            start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
            end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
        ),
    ) {
        val pagerState = rememberPagerState(currentPage) { categories.size }

        val scope = rememberCoroutineScope()
        var isRefreshing by remember(pagerState.currentPage) { mutableStateOf(false) }

        if (showPageTabs && categories.isNotEmpty() && (categories.size > 1 || !categories.first().isSystemCategory)) {
            LaunchedEffect(categories) {
                // KMK -->
                val targetPage = when {
                    categories.isEmpty() -> 0
                    activeCategoryIndex != pagerState.currentPage -> activeCategoryIndex.coerceAtMost(categories.size - 1)
                    pagerState.currentPage >= categories.size -> categories.size - 1
                    else -> pagerState.currentPage
                }
                if (targetPage != pagerState.currentPage) {
                    pagerState.scrollToPage(targetPage)
                }
                // KMK <--
            }
            LibraryTabs(
                categories = categories,
                pagerState = pagerState,
                getItemCountForCategory = getItemCountForCategory,
                onTabItemClick = {
                    scope.launch {
                        pagerState.animateScrollToPage(it)
                    }
                },
            )
        }

        // KMK -->
        if (selection.isEmpty() && searchQuery.isNullOrEmpty()) {
            ContinueReadingShelf(
                items = continueReading,
                onClickItem = {},
            )

            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                // KMK -->
                item {
                    eu.kanade.presentation.mihon.components.MihoriChip(
                        label = sortLabel ?: stringResource(tachiyomi.i18n.MR.strings.action_sort),
                        selected = false,
                        onClick = onSortClick,
                    )
                }
                // KMK <--
                item {
                    eu.kanade.presentation.mihon.components.MihoriChip(
                        label = stringResource(tachiyomi.i18n.MR.strings.action_filter_unread),
                        selected = filterUnread != tachiyomi.core.common.preference.TriState.DISABLED,
                        onClick = {
                            onQuickFilterClick(eu.kanade.tachiyomi.ui.library.LibraryScreenModel.QuickFilter.UNREAD)
                        },
                    )
                }
                item {
                    eu.kanade.presentation.mihon.components.MihoriChip(
                        label = stringResource(tachiyomi.i18n.MR.strings.label_downloaded),
                        selected = downloadedOnly || filterDownloaded != tachiyomi.core.common.preference.TriState.DISABLED,
                        onClick = {
                            if (!downloadedOnly) {
                                onQuickFilterClick(eu.kanade.tachiyomi.ui.library.LibraryScreenModel.QuickFilter.DOWNLOADED)
                            }
                        },
                    )
                }
                item {
                    eu.kanade.presentation.mihon.components.MihoriChip(
                        label = stringResource(tachiyomi.i18n.MR.strings.label_started),
                        selected = filterStarted != tachiyomi.core.common.preference.TriState.DISABLED,
                        onClick = {
                            onQuickFilterClick(eu.kanade.tachiyomi.ui.library.LibraryScreenModel.QuickFilter.STARTED)
                        },
                    )
                }
                item {
                    eu.kanade.presentation.mihon.components.MihoriChip(
                        label = stringResource(tachiyomi.i18n.MR.strings.completed),
                        selected = filterCompleted != tachiyomi.core.common.preference.TriState.DISABLED,
                        onClick = {
                            onQuickFilterClick(eu.kanade.tachiyomi.ui.library.LibraryScreenModel.QuickFilter.COMPLETED)
                        },
                    )
                }
            }
        }
        // KMK <--

        PullRefresh(
            refreshing = isRefreshing,
            enabled = selection.isEmpty(),
            onRefresh = {
                val started = onRefresh()
                if (!started) return@PullRefresh
                scope.launch {
                    // Fake refresh status but hide it after a second as it's a long running task
                    isRefreshing = true
                    delay(1.seconds)
                    isRefreshing = false
                }
            },
        ) {
            LibraryPager(
                state = pagerState,
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
                hasActiveFilters = hasActiveFilters,
                selection = selection,
                searchQuery = searchQuery,
                onGlobalSearchClicked = onGlobalSearchClicked,
                getCategoryForPage = { page -> categories[page] },
                getDisplayMode = getDisplayMode,
                getColumnsForOrientation = getColumnsForOrientation,
                getItemsForCategory = getItemsForCategory,
                onClickManga = { category, manga ->
                    if (selection.isNotEmpty()) {
                        onToggleSelection(category, manga)
                    } else {
                        onClickManga(manga.manga.id)
                    }
                },
                onLongClickManga = onToggleRangeSelection,
                onClickContinueReading = onContinueReadingClicked,
                // KMK -->
                titleOnCover = titleOnCover,
                // KMK <--
            )
        }

        LaunchedEffect(pagerState.currentPage) {
            onChangeCurrentPage(pagerState.currentPage)
        }
    }
}
