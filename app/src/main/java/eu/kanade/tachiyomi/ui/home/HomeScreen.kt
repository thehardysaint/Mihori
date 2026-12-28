package eu.kanade.tachiyomi.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabNavigator
import eu.kanade.core.preference.asState
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.mihon.components.MihoriNavItem
import eu.kanade.presentation.mihon.components.MihoriNavigationBar
import eu.kanade.presentation.mihon.components.MihoriNavigationRail
import eu.kanade.presentation.mihon.components.MihoriProfileAvatar
import eu.kanade.presentation.more.settings.screen.profile.ProfileSettingsScreen
import eu.kanade.presentation.util.Screen
import eu.kanade.presentation.util.isTabletUi
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.download.DownloadQueueScreen
import eu.kanade.tachiyomi.ui.history.HistoryTab
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.libraryUpdateError.LibraryUpdateErrorScreen
import eu.kanade.tachiyomi.ui.manga.MangaScreen
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.setting.SettingsScreen
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import eu.kanade.tachiyomi.util.system.animatorDurationScale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import soup.compose.material.motion.animation.materialFadeThroughIn
import soup.compose.material.motion.animation.materialFadeThroughOut
import tachiyomi.domain.history.model.HistoryWithRelations
import tachiyomi.domain.history.repository.HistoryRepository
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

object HomeScreen : Screen() {
    @Suppress("unused")
    private fun readResolve(): Any = HomeScreen

    private val librarySearchEvent = Channel<String>()
    private val openTabEvent = Channel<Tab>()
    private val showBottomNavEvent = Channel<Boolean>()

    @Suppress("ConstPropertyName")
    private const val TabFadeDuration = 200

    @Suppress("ConstPropertyName")
    private const val TabNavigatorKey = "HomeTabs"

    private val TABS = listOf(
        // KMK -->
        HomeTab,
        // KMK <--
        LibraryTab,
        UpdatesTab,
        HistoryTab,
        BrowseTab,
        MoreTab,
    )

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow

        // SY -->
        val scope = rememberCoroutineScope()
        val alwaysShowLabel by remember {
            Injekt.get<UiPreferences>().bottomBarLabels.asState(scope)
        }
        // SY <--
        // KMK -->
        val badges by produceState(initialValue = emptyMap<String, Int>()) {
            combine(
                Injekt.get<LibraryPreferences>().newShowUpdatesCount.changes(),
                Injekt.get<LibraryPreferences>().newUpdatesCount.changes(),
                Injekt.get<SourcePreferences>().extensionUpdatesCount.changes(),
            ) { show, updates, extensionUpdates ->
                buildMap {
                    if (show && updates > 0) put(UpdatesTab.key, updates)
                    if (extensionUpdates > 0) put(BrowseTab.key, extensionUpdates)
                }
            }.collectLatest { value = it }
        }

        // KMK -->
        val savedTabKey = remember { Injekt.get<UiPreferences>().lastSelectedTab.get() }
        val initialTab = TABS.firstOrNull { it.key == savedTabKey && it.isEnabled() }
            ?: TABS.firstOrNull { it.isEnabled() }
            ?: LibraryTab
        TabNavigator(
            tab = initialTab,
            key = TabNavigatorKey,
        ) { tabNavigator ->
            // KMK -->
            var selectedNavKey by remember { mutableStateOf(initialTab.key) }

            fun selectTab(tab: eu.kanade.presentation.util.Tab) {
                selectedNavKey = tab.key
                if (tabNavigator.current::class == tab::class) {
                    scope.launch { tab.onReselect(navigator) }
                } else {
                    tabNavigator.current = tab
                }
            }

            @Composable
            fun navItem(
                tab: eu.kanade.presentation.util.Tab,
                label: String = tab.options.title,
                icon: (@Composable (Boolean) -> Unit)? = null,
                badge: Int? = badges[tab.key],
                onClick: () -> Unit = { selectTab(tab) },
            ): MihoriNavItem = MihoriNavItem(
                key = tab.key,
                label = label,
                icon = icon ?: { NavigationIconItem(tab) },
                badge = badge,
                badgeDescription = when (tab) {
                    UpdatesTab -> pluralStringResource(
                        MR.plurals.notification_chapters_generic,
                        count = badges[UpdatesTab.key] ?: 0,
                        badges[UpdatesTab.key] ?: 0,
                    )
                    BrowseTab -> pluralStringResource(
                        MR.plurals.update_check_notification_ext_updates,
                        count = badges[BrowseTab.key] ?: 0,
                        badges[BrowseTab.key] ?: 0,
                    )
                    else -> null
                },
                enabled = tab.isEnabled(),
                onClick = onClick,
            )

            val navItems = listOf(
                navItem(HomeTab, label = stringResource(KMR.strings.tab_home)),
                navItem(HistoryTab, label = stringResource(MR.strings.label_recent_manga)),
                navItem(
                    LibraryTab,
                    label = stringResource(KMR.strings.quick_favorites),
                    icon = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                ),
                navItem(
                    BrowseTab,
                    label = stringResource(MR.strings.browse),
                    icon = { Icon(Icons.Outlined.Explore, contentDescription = null) },
                    onClick = {
                        selectedNavKey = BrowseTab.key
                        if (tabNavigator.current != BrowseTab) tabNavigator.current = BrowseTab
                        BrowseTab.showSources()
                    },
                ),
                MihoriNavItem(
                    key = "feed",
                    label = stringResource(SYMR.strings.feed),
                    icon = { Icon(Icons.Outlined.RssFeed, contentDescription = null) },
                    badge = badges[UpdatesTab.key],
                    badgeDescription = pluralStringResource(
                        MR.plurals.notification_chapters_generic,
                        count = badges[UpdatesTab.key] ?: 0,
                        badges[UpdatesTab.key] ?: 0,
                    ),
                    enabled = true,
                    onClick = {
                        selectedNavKey = "feed"
                        if (tabNavigator.current != BrowseTab) tabNavigator.current = BrowseTab
                        BrowseTab.showFeed()
                    },
                ),
            )
            val lastHistory by produceState<HistoryWithRelations?>(initialValue = null) {
                value = Injekt.get<HistoryRepository>().getLastHistory()
            }
            LaunchedEffect(tabNavigator.current) {
                if (tabNavigator.current != BrowseTab) {
                    selectedNavKey = tabNavigator.current.key
                }
                Injekt.get<UiPreferences>().lastSelectedTab.set(tabNavigator.current.key)
            }
            // KMK <--
            // KMK <--
            // Provide usable navigator to content screen
            CompositionLocalProvider(LocalNavigator provides navigator) {
                Scaffold(
                    startBar = {
                        if (isTabletUi()) {
                            // KMK -->
                            MihoriNavigationRail(
                                items = navItems,
                                selectedKey = selectedNavKey,
                                showLabels = alwaysShowLabel,
                            )
                            // KMK <--
                        }
                    },
                    bottomBar = {
                        if (!isTabletUi()) {
                            val bottomNavVisible by produceState(initialValue = true) {
                                showBottomNavEvent.receiveAsFlow().collectLatest { value = it }
                            }
                            AnimatedVisibility(
                                visible = bottomNavVisible,
                                enter = expandVertically(),
                                exit = shrinkVertically(),
                            ) {
                                // KMK -->
                                MihoriNavigationBar(
                                    items = navItems,
                                    selectedKey = selectedNavKey,
                                    showLabels = alwaysShowLabel,
                                    profileAvatar = {
                                        MihoriProfileAvatar(
                                            coverData = lastHistory?.coverData,
                                            onClick = { navigator.push(ProfileSettingsScreen()) },
                                        )
                                    },
                                )
                                // KMK <--
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets(0),
                ) { contentPadding ->
                    Box(
                        modifier = Modifier
                            .padding(contentPadding)
                            .consumeWindowInsets(contentPadding),
                    ) {
                        // KMK -->
                        val tabFadeDuration = (
                            TabFadeDuration *
                                androidx.compose.ui.platform.LocalContext.current
                                    .animatorDurationScale
                            ).toInt()
                        // KMK <--
                        AnimatedContent(
                            targetState = tabNavigator.current,
                            transitionSpec = {
                                materialFadeThroughIn(initialScale = 1f, durationMillis = tabFadeDuration) togetherWith
                                    materialFadeThroughOut(durationMillis = tabFadeDuration)
                            },
                            label = "tabContent",
                            contentKey = { it.key },
                        ) {
                            tabNavigator.saveableState(key = "currentTab", it) {
                                it.Content()
                            }
                        }
                    }
                }
            }

            val goToLibraryTab = { tabNavigator.current = LibraryTab }

            BackHandler(enabled = tabNavigator.current != LibraryTab, onBack = goToLibraryTab)

            LaunchedEffect(Unit) {
                launch {
                    librarySearchEvent.receiveAsFlow().collectLatest {
                        goToLibraryTab()
                        LibraryTab.search(it)
                    }
                }
                launch {
                    openTabEvent.receiveAsFlow().collectLatest {
                        tabNavigator.current = when (it) {
                            is Tab.Library -> LibraryTab
                            Tab.Updates -> UpdatesTab
                            Tab.History -> HistoryTab
                            is Tab.Browse -> {
                                if (it.toExtensions) {
                                    BrowseTab.showExtension()
                                }
                                BrowseTab
                            }
                            is Tab.More -> MoreTab
                        }

                        if (it is Tab.Library && it.mangaIdToOpen != null) {
                            navigator.push(MangaScreen(it.mangaIdToOpen))
                        }
                        if (it is Tab.More) {
                            if (it.toDownloads) {
                                navigator.push(DownloadQueueScreen)
                                // KMK -->
                            } else if (it.toLibraryUpdateErrors) {
                                navigator.push(LibraryUpdateErrorScreen())
                            } else if (it.toMangadexSettings) {
                                navigator.push(SettingsScreen(SettingsScreen.Destination.Mangadex))
                                // KMK <--
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun NavigationIconItem(tab: eu.kanade.presentation.util.Tab) {
        Icon(
            painter = tab.options.icon!!,
            contentDescription = tab.options.title,
        )
    }

    suspend fun search(query: String) {
        librarySearchEvent.send(query)
    }

    suspend fun openTab(tab: Tab) {
        openTabEvent.send(tab)
    }

    suspend fun showBottomNav(show: Boolean) {
        showBottomNavEvent.send(show)
    }

    sealed interface Tab {
        data class Library(val mangaIdToOpen: Long? = null) : Tab
        data object Updates : Tab
        data object History : Tab
        data class Browse(val toExtensions: Boolean = false) : Tab
        data class More(
            val toDownloads: Boolean,
            // KMK -->
            val toLibraryUpdateErrors: Boolean = false,
            val toMangadexSettings: Boolean = false,
            // KMK <--
        ) : Tab
    }
}
