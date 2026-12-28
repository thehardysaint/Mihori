package eu.kanade.tachiyomi.ui.home

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GetApp
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.library.components.ContinueReadingHero
import eu.kanade.presentation.manga.components.MangaCover
import eu.kanade.presentation.mihon.components.MihoriBadge
import eu.kanade.presentation.mihon.components.MihoriChip
import eu.kanade.presentation.mihon.components.MihoriSectionHeader
import eu.kanade.presentation.mihon.components.MihoriShapes
import eu.kanade.presentation.more.DailyQuote
import eu.kanade.presentation.more.settings.screen.SettingsReaderScreen
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguageScreen
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.browse.source.globalsearch.GlobalSearchScreen
import eu.kanade.tachiyomi.ui.download.DownloadQueueScreen
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.more.OnboardingScreen
import eu.kanade.tachiyomi.ui.setting.SettingsScreen
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import tachiyomi.core.common.util.lang.launchIO
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.history.repository.HistoryRepository
import tachiyomi.domain.library.model.LibraryManga
import tachiyomi.domain.manga.interactor.GetLibraryManga
import tachiyomi.domain.updates.interactor.GetUpdates
import tachiyomi.domain.updates.model.UpdatesWithRelations
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random
import tachiyomi.domain.manga.model.MangaCover as DomainMangaCover
import tachiyomi.domain.source.interactor.GetSavedSearchGlobalFeed as DomainGetSavedSearchGlobalFeed

// KMK -->
data object HomeTab : Tab {
    @Suppress("unused")
    private fun readResolve(): Any = HomeTab

    override val options: TabOptions
        @Composable
        get() {
            // KMK -->
            return TabOptions(
                index = 0u,
                title = stringResource(KMR.strings.tab_home),
                icon = androidx.compose.ui.graphics.vector.rememberVectorPainter(Icons.Filled.Home),
            )
            // KMK <--
        }

    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        return remember {
            Injekt.get<UiPreferences>().showNavHome.asState(scope)
        }.value
    }

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val tabNavigator = LocalTabNavigator.current
        val context = LocalContext.current
        val screenModel = rememberScreenModel { HomeScreenModel() }
        val state by screenModel.state.collectAsState()
        val currentOnOpenManga by rememberUpdatedState<(Long) -> Unit>({ id -> navigator.push(MangaScreen(id)) })

        Scaffold { paddingValues ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = paddingValues + PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(KMR.strings.tab_home),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MihoriShapes.Pill,
                            modifier = Modifier
                                .weight(1f)
                                .clip(MihoriShapes.Pill)
                                .clickable { navigator.push(GlobalSearchScreen()) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null)
                                Text(
                                    text = stringResource(MR.strings.action_search),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { navigator.push(AppLanguageScreen()) }) {
                            Icon(Icons.Outlined.Language, contentDescription = null)
                        }
                        IconButton(onClick = { tabNavigator.current = MoreTab }) {
                            Icon(Icons.Outlined.Menu, contentDescription = null)
                        }
                    }
                }

                if (state.continueReading.isNotEmpty()) {
                    item {
                        ContinueReadingHero(
                            items = state.continueReading,
                            onClickItem = {},
                        )
                    }
                }

                if (state.history.isNotEmpty()) {
                    item {
                        MihoriSectionHeader(
                            title = stringResource(MR.strings.label_recent_manga),
                            count = state.historyCount,
                            action = {
                                HomeSectionAction(
                                    onArrow = { tabNavigator.current = HistoryTab },
                                    onSettings = { navigator.push(SettingsScreen()) },
                                )
                            },
                            horizontalPadding = 0.dp,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.history, key = { "home-history-${it.id}" }) { entry ->
                                HomeCoverItem(
                                    coverData = entry.coverData,
                                    title = entry.title,
                                    onClick = { currentOnOpenManga(entry.mangaId) },
                                )
                            }
                        }
                    }
                }

                if (state.updates.isNotEmpty()) {
                    item {
                        MihoriSectionHeader(
                            title = stringResource(MR.strings.label_recent_updates),
                            count = state.updatesCount,
                            action = {
                                HomeSectionAction(
                                    onArrow = { tabNavigator.current = UpdatesTab },
                                    onSettings = { navigator.push(SettingsScreen()) },
                                )
                            },
                            horizontalPadding = 0.dp,
                        )
                    }
                    items(
                        items = state.updates,
                        key = { "home-update-${it.first.mangaId}" },
                    ) { (entry, count) ->
                        HomeUpdateRow(
                            entry = entry,
                            newChapters = count,
                            onClick = { currentOnOpenManga(entry.mangaId) },
                        )
                    }
                }

                if (state.suggestions.isNotEmpty()) {
                    item {
                        MihoriSectionHeader(
                            title = stringResource(KMR.strings.home_suggestions),
                            count = state.suggestions.size,
                            action = {
                                HomeSectionAction(
                                    onArrow = { tabNavigator.current = BrowseTab },
                                    onSettings = { navigator.push(SettingsScreen()) },
                                )
                            },
                            horizontalPadding = 0.dp,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.suggestions, key = { "home-suggestion-${it.id}" }) { manga ->
                                HomeCoverItem(
                                    coverData = DomainMangaCover(
                                        mangaId = manga.id,
                                        sourceId = manga.manga.source,
                                        isMangaFavorite = manga.manga.favorite,
                                        ogUrl = manga.manga.thumbnailUrl,
                                        lastModified = manga.manga.coverLastModified,
                                    ),
                                    title = manga.manga.title,
                                    onClick = { currentOnOpenManga(manga.id) },
                                )
                            }
                        }
                    }
                }

                if (state.recentSearches.isNotEmpty()) {
                    item {
                        MihoriSectionHeader(
                            title = stringResource(KMR.strings.home_recent_searches),
                            count = state.recentSearches.size,
                            action = {
                                HomeSectionAction(
                                    onSettings = { navigator.push(SettingsScreen()) },
                                )
                            },
                            horizontalPadding = 0.dp,
                        )
                        androidx.compose.foundation.layout.FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.recentSearches.forEach { query ->
                                MihoriChip(
                                    label = query,
                                    selected = false,
                                    onClick = { navigator.push(GlobalSearchScreen(query)) },
                                    leadingIcon = Icons.Outlined.History,
                                )
                            }
                        }
                    }
                }

                item {
                    MihoriSectionHeader(
                        title = stringResource(KMR.strings.home_quick_access),
                        action = {
                            HomeSectionAction(
                                onSettings = { navigator.push(SettingsScreen()) },
                            )
                        },
                        horizontalPadding = 0.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val tiles = listOf(
                            QuickAction(
                                icon = Icons.Outlined.AutoFixHigh,
                                label = stringResource(KMR.strings.quick_wizard),
                                onClick = { navigator.push(OnboardingScreen()) },
                            ),
                            QuickAction(
                                icon = Icons.Filled.Favorite,
                                label = stringResource(KMR.strings.quick_favorites),
                                onClick = { tabNavigator.current = LibraryTab },
                            ),
                            QuickAction(
                                icon = Icons.Outlined.BookmarkBorder,
                                label = stringResource(KMR.strings.quick_bookmarks),
                                onClick = { tabNavigator.current = LibraryTab },
                            ),
                            QuickAction(
                                icon = Icons.Outlined.Folder,
                                label = stringResource(KMR.strings.quick_local_storage),
                                onClick = { navigator.push(SettingsScreen(SettingsScreen.Destination.DataAndStorage)) },
                            ),
                            QuickAction(
                                icon = Icons.Outlined.GetApp,
                                label = stringResource(KMR.strings.quick_downloads),
                                onClick = { navigator.push(DownloadQueueScreen) },
                            ),
                            QuickAction(
                                icon = Icons.Filled.Casino,
                                label = stringResource(KMR.strings.quick_random),
                                onClick = { state.suggestions.randomOrNull()?.let { currentOnOpenManga(it.id) } },
                            ),
                            QuickAction(
                                icon = Icons.Outlined.Extension,
                                label = stringResource(KMR.strings.quick_extensions),
                                onClick = {
                                    tabNavigator.current = BrowseTab
                                    BrowseTab.showExtension()
                                },
                            ),
                            QuickAction(
                                icon = Icons.Outlined.Translate,
                                label = stringResource(KMR.strings.quick_translation),
                                onClick = { navigator.push(AppLanguageScreen()) },
                            ),
                            QuickAction(
                                icon = Icons.AutoMirrored.Outlined.MenuBook,
                                label = stringResource(KMR.strings.quick_reader_settings),
                                onClick = { navigator.push(SettingsReaderScreen) },
                            ),
                            QuickAction(
                                icon = Icons.Outlined.Settings,
                                label = stringResource(MR.strings.label_settings),
                                onClick = { navigator.push(SettingsScreen()) },
                            ),
                        )
                        val rows = listOf(
                            tiles.take(4),
                            tiles.drop(4).take(3),
                            tiles.drop(7),
                        )
                        rows.forEach { rowTiles ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                rowTiles.forEach { action ->
                                    QuickTile(
                                        icon = action.icon,
                                        label = action.label,
                                        tone = tiles.indexOf(action) % 3,
                                        modifier = Modifier.weight(1f),
                                        onClick = action.onClick,
                                    )
                                }
                                repeat(4 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                item {
                    DailyQuote()
                }
            }
        }
    }
}

@Composable
private fun HomeCoverItem(
    coverData: DomainMangaCover,
    title: String,
    onClick: () -> Unit,
    badge: Int? = null,
) {
    Column(modifier = Modifier.width(120.dp)) {
        Box {
            MangaCover.Book(
                modifier = Modifier
                    .width(120.dp)
                    .clickable(onClick = onClick),
                data = coverData,
                shape = MihoriShapes.Tile,
            )
            if (badge != null) {
                MihoriBadge(
                    count = badge,
                    accent = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun HomeSectionAction(
    onArrow: (() -> Unit)? = null,
    onSettings: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (onArrow != null) {
            Text(
                text = "→",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onArrow),
            )
        }
        IconButton(onClick = onSettings) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun HomeUpdateRow(
    entry: UpdatesWithRelations,
    newChapters: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MangaCover.Book(
            modifier = Modifier.size(width = 64.dp, height = 96.dp),
            data = entry.coverData,
            shape = MihoriShapes.Tile,
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = entry.mangaTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = pluralStringResource(
                    MR.plurals.notification_chapters_generic,
                    count = newChapters,
                    newChapters,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entry.scanlator?.takeIf { it.isNotBlank() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    tone: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (tone) {
        0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
        1 -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = MihoriShapes.Tile,
        color = containerColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class QuickAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
)

private data class HomeUiState(
    val continueReading: List<HistoryWithRelations> = emptyList(),
    val history: List<HistoryWithRelations> = emptyList(),
    val historyCount: Int = 0,
    val updates: List<Pair<UpdatesWithRelations, Int>> = emptyList(),
    val updatesCount: Int = 0,
    val suggestions: List<LibraryManga> = emptyList(),
    val recentSearches: List<String> = emptyList(),
)

private class HomeScreenModel(
    private val historyRepository: HistoryRepository = Injekt.get(),
    private val getUpdates: GetUpdates = Injekt.get(),
    private val getLibraryManga: GetLibraryManga = Injekt.get(),
    private val getSavedSearchGlobalFeed: DomainGetSavedSearchGlobalFeed = Injekt.get(),
) : ScreenModel {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        screenModelScope.launchIO {
            historyRepository.getHistory("", false, false, false)
                .distinctUntilChanged()
                .collectLatest { histories ->
                    _state.update {
                        it.copy(
                            continueReading = histories.filter { h -> h.unreadCount > 0 }.take(10),
                            history = histories.take(12),
                            historyCount = histories.size,
                        )
                    }
                }
        }
        screenModelScope.launchIO {
            val since = LocalDate.now().minusMonths(3).atStartOfDay(ZoneOffset.UTC).toInstant()
            getUpdates.subscribe(since, null, null, null, false)
                .distinctUntilChanged()
                .collectLatest { updates ->
                    val grouped = updates.groupBy { it.mangaId }.values
                        .map { group -> group.first() to group.size }
                    _state.update {
                        it.copy(updates = grouped.take(12), updatesCount = grouped.size)
                    }
                }
        }
        screenModelScope.launchIO {
            getLibraryManga.subscribe()
                .distinctUntilChanged()
                .collectLatest { library ->
                    val seed = LocalDate.now().toEpochDay()
                    _state.update {
                        it.copy(suggestions = library.shuffled(Random(seed)).take(12))
                    }
                }
        }
        screenModelScope.launchIO {
            runCatching { getSavedSearchGlobalFeed.await() }
                .getOrDefault(emptyList())
                .let { searches ->
                    _state.update {
                        it.copy(recentSearches = searches.mapNotNull { s -> s.query?.takeIf { q -> q.isNotBlank() } }.take(8))
                    }
                }
        }
    }
}
// KMK <--
