package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.mihon.components.MihoriPillTab
import eu.kanade.presentation.mihon.components.MihoriPillTabs
import kotlinx.collections.immutable.toImmutableList
import tachiyomi.domain.category.model.Category

@Composable
internal fun LibraryTabs(
    categories: List<Category>,
    pagerState: PagerState,
    getItemCountForCategory: (Category) -> Int?,
    onTabItemClick: (Int) -> Unit,
) {
    val currentPageIndex = pagerState.currentPage.coerceAtMost(categories.lastIndex)
    Column(modifier = Modifier.zIndex(2f)) {
        // KMK -->
        MihoriPillTabs(
            tabs = categories.map { category ->
                MihoriPillTab(
                    label = category.visualName,
                    count = getItemCountForCategory(category),
                )
            }.toImmutableList(),
            selectedIndex = currentPageIndex,
            onSelect = onTabItemClick,
        )
        // KMK <--
    }
}
