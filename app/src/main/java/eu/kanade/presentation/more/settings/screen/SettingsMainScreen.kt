package eu.kanade.presentation.more.settings.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GetApp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import dev.icerock.moko.resources.StringResource
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.mihon.components.MihoriCard
import eu.kanade.presentation.mihon.components.MihoriSectionHeader
import eu.kanade.presentation.mihon.components.MihoriShapes
import eu.kanade.presentation.more.settings.screen.about.AboutScreen
import eu.kanade.presentation.more.settings.screen.diagnostics.SupportDiagnosticsScreen
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.util.LocalBackPress
import eu.kanade.presentation.util.Screen
import exh.assets.EhAssets
import exh.assets.ehassets.EhLogo
import exh.assets.ehassets.MangadexLogo
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import cafe.adriel.voyager.core.screen.Screen as VoyagerScreen

object SettingsMainScreen : Screen() {
    @Suppress("unused")
    private fun readResolve(): Any = SettingsMainScreen

    @Composable
    override fun Content() {
        Content(twoPane = false)
    }

    @Composable
    private fun getPalerSurface(): Color {
        val surface = MaterialTheme.colorScheme.surface
        val dark = isSystemInDarkTheme()
        return remember(surface, dark) {
            val arr = FloatArray(3)
            ColorUtils.colorToHSL(surface.toArgb(), arr)
            arr[2] = if (dark) {
                arr[2] - 0.05f
            } else {
                arr[2] + 0.02f
            }.coerceIn(0f, 1f)
            Color.hsl(arr[0], arr[1], arr[2])
        }
    }

    @Composable
    fun Content(twoPane: Boolean) {
        val navigator = LocalNavigator.currentOrThrow
        val backPress = LocalBackPress.currentOrThrow
        val containerColor = if (twoPane) getPalerSurface() else MaterialTheme.colorScheme.surface
        val topBarState = rememberTopAppBarState()

        Scaffold(
            topBarScrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(topBarState),
            topBar = { scrollBehavior ->
                AppBar(
                    title = stringResource(MR.strings.label_settings),
                    navigateUp = backPress::invoke,
                    actions = {
                        AppBarActions(
                            persistentListOf(
                                AppBar.Action(
                                    title = stringResource(MR.strings.action_search),
                                    icon = Icons.Outlined.Search,
                                    onClick = { navigator.navigate(SettingsSearchScreen(), twoPane) },
                                ),
                            ),
                        )
                    },
                    scrollBehavior = scrollBehavior,
                )
            },
            containerColor = containerColor,
            content = { contentPadding ->
                val state = rememberLazyListState()
                // SY -->
                val items = items.filter { it.screen !is SearchableSettings || it.screen.isEnabled() }
                // SY <--
                val indexSelected = if (twoPane) {
                    items.indexOfFirst { it.screen::class == navigator.items.first()::class }
                        .also {
                            LaunchedEffect(Unit) {
                                state.animateScrollToItem(it)
                                if (it > 0) {
                                    // Lift scroll
                                    topBarState.contentOffset = topBarState.heightOffsetLimit
                                }
                            }
                        }
                } else {
                    null
                }

                LazyColumn(
                    state = state,
                    contentPadding = contentPadding,
                ) {
                    // KMK -->
                    item(key = "settings-search-pill") {
                        androidx.compose.material3.Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = MihoriShapes.Pill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .clip(MihoriShapes.Pill)
                                .clickable { navigator.navigate(SettingsSearchScreen(), twoPane) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null)
                                Text(
                                    text = stringResource(KMR.strings.settings_search_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    val sectionDefs = listOf(
                        KMR.strings.settings_section_reading to listOf(
                            SettingsAppearanceScreen::class,
                            SettingsReaderScreen::class,
                            SettingsDownloadScreen::class,
                        ),
                        KMR.strings.settings_section_sync to listOf(
                            SettingsTrackingScreen::class,
                            SettingsConnectionScreen::class,
                        ),
                        KMR.strings.library_section to listOf(
                            SettingsLibraryScreen::class,
                            SettingsBrowseScreen::class,
                            SettingsDataScreen::class,
                        ),
                        KMR.strings.settings_section_system to listOf(
                            SettingsSecurityScreen::class,
                            SupportDiagnosticsScreen::class,
                            SettingsAdvancedScreen::class,
                            SettingsEhScreen::class,
                            SettingsMangadexScreen::class,
                        ),
                    )

                    sectionDefs.forEach { (titleRes, screenClasses) ->
                        val sectionItems = items.filter { item -> item.screen::class in screenClasses }
                        if (sectionItems.isNotEmpty()) {
                            item(key = "settings-section-${titleRes.hashCode()}") {
                                MihoriSectionHeader(title = stringResource(titleRes).uppercase())
                            }
                            item(key = "settings-card-${titleRes.hashCode()}") {
                                MihoriCard(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                ) {
                                    Column {
                                        sectionItems.forEachIndexed { index, item ->
                                            val itemIndex = items.indexOf(item)
                                            val selected = indexSelected == itemIndex
                                            var modifier: Modifier = Modifier
                                            var contentColor = LocalContentColor.current
                                            if (twoPane) {
                                                modifier = Modifier
                                                    .then(
                                                        if (selected) {
                                                            Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                if (selected) {
                                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            }
                                            CompositionLocalProvider(LocalContentColor provides contentColor) {
                                                TextPreferenceWidget(
                                                    modifier = modifier,
                                                    title = stringResource(item.titleRes),
                                                    subtitle = item.formatSubtitle(),
                                                    icon = item.icon,
                                                    onPreferenceClick = { navigator.navigate(item.screen, twoPane) },
                                                )
                                            }
                                            if (index != sectionItems.lastIndex) {
                                                HorizontalDivider(modifier = Modifier.padding(start = 72.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val aboutItem = items.firstOrNull { it.screen is AboutScreen }
                    if (aboutItem != null) {
                        item(key = "settings-about-card") {
                            MihoriCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                TextPreferenceWidget(
                                    title = stringResource(aboutItem.titleRes),
                                    subtitle = aboutItem.formatSubtitle(),
                                    icon = aboutItem.icon,
                                    onPreferenceClick = { navigator.navigate(aboutItem.screen, twoPane) },
                                )
                            }
                        }
                    }
                    // KMK <--
                }
            },
        )
    }

    private fun Navigator.navigate(screen: VoyagerScreen, twoPane: Boolean) {
        if (twoPane) replaceAll(screen) else push(screen)
    }

    private data class Item(
        val titleRes: StringResource,
        val subtitleRes: StringResource,
        val formatSubtitle: @Composable () -> String = { stringResource(subtitleRes) },
        val icon: ImageVector,
        val screen: VoyagerScreen,
    )

    private val items = listOf(
        Item(
            titleRes = MR.strings.pref_category_appearance,
            subtitleRes = MR.strings.pref_appearance_summary,
            icon = Icons.Outlined.Palette,
            screen = SettingsAppearanceScreen,
        ),
        Item(
            titleRes = MR.strings.pref_category_library,
            subtitleRes = MR.strings.pref_library_summary,
            icon = Icons.Outlined.CollectionsBookmark,
            screen = SettingsLibraryScreen,
        ),
        Item(
            titleRes = MR.strings.pref_category_reader,
            subtitleRes = MR.strings.pref_reader_summary,
            icon = Icons.AutoMirrored.Outlined.ChromeReaderMode,
            screen = SettingsReaderScreen,
        ),
        Item(
            titleRes = MR.strings.pref_category_downloads,
            subtitleRes = MR.strings.pref_downloads_summary,
            icon = Icons.Outlined.GetApp,
            screen = SettingsDownloadScreen,
        ),
        Item(
            titleRes = MR.strings.pref_category_tracking,
            subtitleRes = MR.strings.pref_tracking_summary,
            icon = Icons.Outlined.Sync,
            screen = SettingsTrackingScreen,
        ),
        // AM (CONNECTIONS) -->
        Item(
            titleRes = KMR.strings.pref_category_connections,
            subtitleRes = KMR.strings.pref_connections_summary,
            icon = Icons.Outlined.Link,
            screen = SettingsConnectionScreen,
        ),
        // <-- AM (CONNECTIONS)
        Item(
            titleRes = MR.strings.browse,
            subtitleRes = MR.strings.pref_browse_summary,
            icon = Icons.Outlined.Explore,
            screen = SettingsBrowseScreen,
        ),
        Item(
            titleRes = MR.strings.label_data_storage,
            subtitleRes = MR.strings.pref_backup_summary,
            icon = Icons.Outlined.Storage,
            screen = SettingsDataScreen,
        ),
        Item(
            titleRes = MR.strings.pref_category_security,
            subtitleRes = MR.strings.pref_security_summary,
            icon = Icons.Outlined.Security,
            screen = SettingsSecurityScreen,
        ),
        // KMK -->
        Item(
            titleRes = KMR.strings.pref_category_support,
            subtitleRes = KMR.strings.pref_support_summary,
            icon = Icons.Outlined.BugReport,
            screen = SupportDiagnosticsScreen(),
        ),
        // KMK <--
        // SY -->
        Item(
            titleRes = SYMR.strings.pref_category_eh,
            subtitleRes = SYMR.strings.pref_ehentai_summary,
            icon = EhAssets.EhLogo,
            screen = SettingsEhScreen,
        ),
        Item(
            titleRes = SYMR.strings.pref_category_mangadex,
            subtitleRes = SYMR.strings.pref_mangadex_summary,
            icon = EhAssets.MangadexLogo,
            screen = SettingsMangadexScreen,
        ),
        // SY <--
        Item(
            titleRes = MR.strings.pref_category_advanced,
            subtitleRes = MR.strings.pref_advanced_summary,
            icon = Icons.Outlined.Code,
            screen = SettingsAdvancedScreen,
        ),
        Item(
            titleRes = MR.strings.pref_category_about,
            subtitleRes = StringResource(0),
            formatSubtitle = {
                "${stringResource(MR.strings.app_name)} ${AboutScreen.getVersionName(withBuildDate = false)}"
            },
            icon = Icons.Outlined.Info,
            screen = AboutScreen(),
        ),
    )
}
