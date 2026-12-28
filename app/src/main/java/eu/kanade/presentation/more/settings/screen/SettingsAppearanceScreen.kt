package eu.kanade.presentation.more.settings.screen

import android.app.Activity
import android.graphics.drawable.Drawable
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.materialkolor.PaletteStyle
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.domain.ui.model.TabletUiMode
import eu.kanade.domain.ui.model.ThemeMode
import eu.kanade.domain.ui.model.setAppCompatDelegateThemeMode
import eu.kanade.presentation.launch.LaunchAnimation
import eu.kanade.presentation.launch.LaunchAnimationSpeed
import eu.kanade.presentation.launch.LaunchBackground
import eu.kanade.presentation.launch.MihoriLaunchAnimation
import eu.kanade.presentation.launch.launchBackgroundColor
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.appearance.AppCustomThemeColorPickerScreen
import eu.kanade.presentation.more.settings.screen.appearance.AppLanguageScreen
import eu.kanade.presentation.more.settings.screen.appearance.BackgroundSettingsScreen
import eu.kanade.presentation.more.settings.widget.AppThemeModePreferenceWidget
import eu.kanade.presentation.more.settings.widget.AppThemePreferenceWidget
import eu.kanade.tachiyomi.util.system.AppIcon
import eu.kanade.tachiyomi.util.system.currentAppIcon
import eu.kanade.tachiyomi.util.system.setAppIcon
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableMap
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.LocalDate

object SettingsAppearanceScreen : SearchableSettings {
    @Suppress("unused")
    private fun readResolve(): Any = SettingsAppearanceScreen

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.pref_category_appearance

    @Composable
    override fun getPreferences(): List<Preference> {
        val uiPreferences = remember { Injekt.get<UiPreferences>() }

        return listOf(
            getThemeGroup(uiPreferences = uiPreferences),
            // KMK -->
            getStartupGroup(uiPreferences = uiPreferences),
            getMangaInfoThemeGroup(uiPreferences = uiPreferences),
            // KMK <--
            getDisplayGroup(uiPreferences = uiPreferences),
            // SY -->
            getNavbarGroup(uiPreferences = uiPreferences),
            getForkGroup(uiPreferences = uiPreferences),
            // SY <--
        )
    }

    @Composable
    private fun getThemeGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        val themeModePref = uiPreferences.themeMode
        val themeMode by themeModePref.collectAsState()

        val appThemePref = uiPreferences.appTheme
        val appTheme by appThemePref.collectAsState()

        val amoledPref = uiPreferences.themeDarkAmoled
        val amoled by amoledPref.collectAsState()

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_theme),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(MR.strings.pref_app_theme),
                ) {
                    Column {
                        AppThemeModePreferenceWidget(
                            value = themeMode,
                            onItemClick = {
                                themeModePref.set(it)
                                setAppCompatDelegateThemeMode(it)
                            },
                        )

                        AppThemePreferenceWidget(
                            value = appTheme,
                            amoled = amoled,
                            onItemClick = { appThemePref.set(it) },
                        )
                    }
                },
                // KMK -->
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(KMR.strings.pref_custom_color),
                    subtitle = stringResource(KMR.strings.custom_color_description),
                    enabled = appTheme == AppTheme.CUSTOM,
                    onClick = { navigator.push(AppCustomThemeColorPickerScreen()) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.customThemeStyle,
                    entries = PaletteStyle.entries
                        .associateWith {
                            when (it) {
                                PaletteStyle.TonalSpot ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_tonalspot)
                                PaletteStyle.Neutral ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_neutral)
                                PaletteStyle.Vibrant ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_vibrant)
                                PaletteStyle.Expressive ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_expressive)
                                PaletteStyle.Rainbow ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_rainbow)
                                PaletteStyle.FruitSalad ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_fruitsalad)
                                PaletteStyle.Monochrome ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_monochrome)
                                PaletteStyle.Fidelity ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_fidelity)
                                PaletteStyle.Content ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_content)
                            }
                        }
                        .toImmutableMap(),
                    title = stringResource(KMR.strings.pref_custom_theme_style),
                    enabled = appTheme == AppTheme.CUSTOM,
                    onValueChanged = {
                        (context as? Activity)?.let { ActivityCompat.recreate(it) }
                        true
                    },
                ),
                // KMK <--
                Preference.PreferenceItem.SwitchPreference(
                    preference = amoledPref,
                    title = stringResource(MR.strings.pref_dark_theme_pure_black),
                    enabled = themeMode != ThemeMode.LIGHT,
                    onValueChanged = {
                        (context as? Activity)?.let { ActivityCompat.recreate(it) }
                        true
                    },
                ),
            ),
        )
    }

    // KMK -->
    @Composable
    private fun getStartupGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        var previewLaunch by remember { mutableStateOf(false) }

        if (previewLaunch) {
            MihoriLaunchAnimation(
                animation = uiPreferences.launchAnimation.get(),
                background = launchBackgroundColor(
                    background = uiPreferences.launchBackground.get(),
                    customColor = uiPreferences.splashColor.get(),
                ),
                showName = uiPreferences.launchShowName.get(),
                speed = uiPreferences.launchAnimationSpeed.get().factor,
                tapToSkip = true,
                onFinished = { previewLaunch = false },
            )
        }

        return Preference.PreferenceGroup(
            title = stringResource(KMR.strings.pref_category_startup),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.launchAnimation,
                    entries = LaunchAnimation.entries
                        .associateWith { stringResource(it.titleRes) }
                        .toImmutableMap(),
                    title = stringResource(KMR.strings.pref_launch_animation),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.launchAnimationSpeed,
                    entries = LaunchAnimationSpeed.entries
                        .associateWith {
                            stringResource(
                                when (it) {
                                    LaunchAnimationSpeed.SLOW -> KMR.strings.launch_speed_slow
                                    LaunchAnimationSpeed.NORMAL -> KMR.strings.launch_speed_normal
                                    LaunchAnimationSpeed.FAST -> KMR.strings.launch_speed_fast
                                },
                            )
                        }
                        .toImmutableMap(),
                    title = stringResource(KMR.strings.pref_launch_animation_speed),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.launchBackground,
                    entries = LaunchBackground.entries
                        .associateWith {
                            stringResource(
                                when (it) {
                                    LaunchBackground.THEME -> KMR.strings.launch_background_theme
                                    LaunchBackground.DARK -> KMR.strings.launch_background_dark
                                    LaunchBackground.LIGHT -> KMR.strings.launch_background_light
                                    LaunchBackground.CUSTOM -> KMR.strings.launch_background_custom
                                },
                            )
                        }
                        .toImmutableMap(),
                    title = stringResource(KMR.strings.pref_launch_background),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.launchShowName,
                    title = stringResource(KMR.strings.pref_launch_show_name),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.launchTapSkip,
                    title = stringResource(KMR.strings.pref_launch_tap_skip),
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(KMR.strings.pref_launch_preview),
                    onClick = { previewLaunch = true },
                ),
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(KMR.strings.pref_category_background),
                    subtitle = stringResource(KMR.strings.pref_background_summary),
                    onClick = { navigator.push(BackgroundSettingsScreen()) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.splashColor,
                    entries = StartupColors
                        .associate { it.first to stringResource(it.second) }
                        .toImmutableMap(),
                    title = stringResource(KMR.strings.pref_startup_background),
                    subtitle = stringResource(KMR.strings.pref_startup_background_summary),
                ),
                Preference.PreferenceItem.CustomPreference(
                    title = stringResource(KMR.strings.pref_app_icon),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(KMR.strings.pref_app_icon_summary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AppIconGrid()
                    }
                },
            ),
        )
    }

    @Composable
    private fun getMangaInfoThemeGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val scope = rememberCoroutineScope()
        val mangaInfoThemeCoverBased by remember {
            Injekt.get<UiPreferences>().themeCoverBased.asState(scope)
        }
        return Preference.PreferenceGroup(
            title = stringResource(KMR.strings.pref_manga_info),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.themeCoverBased,
                    title = stringResource(KMR.strings.pref_theme_cover_based),
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.themeCoverBasedStyle,
                    entries = PaletteStyle.entries
                        .associateWith {
                            when (it) {
                                PaletteStyle.TonalSpot ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_tonalspot)
                                PaletteStyle.Neutral ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_neutral)
                                PaletteStyle.Vibrant ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_vibrant)
                                PaletteStyle.Expressive ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_expressive)
                                PaletteStyle.Rainbow ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_rainbow)
                                PaletteStyle.FruitSalad ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_fruitsalad)
                                PaletteStyle.Monochrome ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_monochrome)
                                PaletteStyle.Fidelity ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_fidelity)
                                PaletteStyle.Content ->
                                    stringResource(KMR.strings.pref_theme_cover_based_style_content)
                            }
                        }
                        .toImmutableMap(),
                    title = stringResource(KMR.strings.pref_theme_cover_based_style),
                    enabled = mangaInfoThemeCoverBased,
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.detailsPageStyle,
                    entries = eu.kanade.domain.ui.model.DetailsPageStyle.entries
                        .associateWith {
                            stringResource(
                                when (it) {
                                    eu.kanade.domain.ui.model.DetailsPageStyle.MODERN ->
                                        KMR.strings.details_style_modern
                                    // KMK -->
                                    eu.kanade.domain.ui.model.DetailsPageStyle.HERO ->
                                        KMR.strings.details_style_hero
                                    eu.kanade.domain.ui.model.DetailsPageStyle.DETAILED ->
                                        KMR.strings.details_style_detailed
                                    // KMK <--
                                    eu.kanade.domain.ui.model.DetailsPageStyle.CLASSIC ->
                                        KMR.strings.details_style_classic
                                },
                            )
                        }
                        .toImmutableMap(),
                    title = stringResource(KMR.strings.details_page_style),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.usePanoramaCoverMangaInfo,
                    title = stringResource(KMR.strings.pref_panorama_cover),
                    subtitle = stringResource(KMR.strings.pref_panorama_cover_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.topAlignCover,
                    title = stringResource(KMR.strings.pref_top_align_cover),
                    subtitle = stringResource(KMR.strings.pref_top_align_cover_summary),
                ),
            ),
        )
    }
    // KMK <--

    @Composable
    private fun getDisplayGroup(
        uiPreferences: UiPreferences,
    ): Preference.PreferenceGroup {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow

        val now = remember { LocalDate.now() }

        val dateFormat by uiPreferences.dateFormat.collectAsState()
        val formattedNow = remember(dateFormat) {
            UiPreferences.dateFormat(dateFormat).format(now)
        }

        val currentLanguage = remember {
            AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag() ?: ""
        }

        return Preference.PreferenceGroup(
            title = stringResource(MR.strings.pref_category_display),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.TextPreference(
                    title = stringResource(MR.strings.pref_app_language) +
                        if (currentLanguage.isNotEmpty() && !currentLanguage.startsWith("en")) " (App Language)" else "",
                    onClick = { navigator.push(AppLanguageScreen()) },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.tabletUiMode,
                    entries = TabletUiMode.entries
                        .associateWith { stringResource(it.titleRes) }
                        .toImmutableMap(),
                    title = stringResource(MR.strings.pref_tablet_ui_mode),
                    onValueChanged = {
                        context.toast(MR.strings.requires_app_restart)
                        true
                    },
                ),
                Preference.PreferenceItem.ListPreference(
                    preference = uiPreferences.dateFormat,
                    entries = DateFormats
                        .associateWith {
                            val formattedDate = UiPreferences.dateFormat(it).format(now)
                            "${it.ifEmpty { stringResource(MR.strings.label_default) }} ($formattedDate)"
                        }
                        .toImmutableMap(),
                    title = stringResource(MR.strings.pref_date_format),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.relativeTime,
                    title = stringResource(MR.strings.pref_relative_format),
                    subtitle = stringResource(
                        MR.strings.pref_relative_format_summary,
                        stringResource(MR.strings.relative_time_today),
                        formattedNow,
                    ),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.imagesInDescription,
                    title = stringResource(MR.strings.pref_display_images_description),
                ),
                // KMK -->
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.frostedChrome,
                    title = stringResource(KMR.strings.pref_frosted_chrome),
                    subtitle = stringResource(KMR.strings.pref_frosted_chrome_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.compactChapterRows,
                    title = stringResource(KMR.strings.pref_compact_chapter_rows),
                ),
                // KMK <--
            ),
        )
    }

    // SY -->
    @Composable
    fun getForkGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
        val previewsRowCount by uiPreferences.previewsRowCount.collectAsState()

        return Preference.PreferenceGroup(
            stringResource(SYMR.strings.pref_category_fork),
            preferenceItems = persistentListOf(
                // KMK -->
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.usePanoramaCoverFlow,
                    title = stringResource(KMR.strings.pref_panorama_cover_flow),
                    subtitle = stringResource(KMR.strings.pref_panorama_cover_flow_summary),
                ),
                // KMK <--
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.expandFilters,
                    title = stringResource(SYMR.strings.toggle_expand_search_filters),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.recommendsInOverflow,
                    title = stringResource(SYMR.strings.put_recommends_in_overflow),
                    subtitle = stringResource(SYMR.strings.put_recommends_in_overflow_summary),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.mergeInOverflow,
                    title = stringResource(SYMR.strings.put_merge_in_overflow),
                    subtitle = stringResource(SYMR.strings.put_merge_in_overflow_summary),
                ),
                Preference.PreferenceItem.SliderPreference(
                    value = previewsRowCount,
                    valueRange = 0..10,
                    title = stringResource(SYMR.strings.pref_previews_row_count),
                    valueString = if (previewsRowCount > 0) {
                        pluralStringResource(
                            SYMR.plurals.row_count,
                            previewsRowCount,
                            previewsRowCount,
                        )
                    } else {
                        stringResource(MR.strings.disabled)
                    },
                    onValueChanged = { uiPreferences.previewsRowCount.set(it) },
                ),
            ),
        )
    }

    @Composable
    fun getNavbarGroup(uiPreferences: UiPreferences): Preference.PreferenceGroup {
        return Preference.PreferenceGroup(
            stringResource(SYMR.strings.pref_category_navbar),
            preferenceItems = persistentListOf(
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavUpdates,
                    title = stringResource(SYMR.strings.pref_hide_updates_button),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavHistory,
                    title = stringResource(SYMR.strings.pref_hide_history_button),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.bottomBarLabels,
                    title = stringResource(SYMR.strings.pref_show_bottom_bar_labels),
                ),
                // KMK -->
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavHome,
                    title = stringResource(KMR.strings.pref_show_home_button),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavLibrary,
                    title = stringResource(KMR.strings.pref_show_library_button),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavBrowse,
                    title = stringResource(KMR.strings.pref_show_browse_button),
                ),
                Preference.PreferenceItem.SwitchPreference(
                    preference = uiPreferences.showNavMore,
                    title = stringResource(KMR.strings.pref_show_more_button),
                ),
                // KMK <--
            ),
        )
    }
    // SY <--
}

@Composable
private fun AppIconGrid() {
    val context = LocalContext.current
    var current by remember { mutableStateOf(context.currentAppIcon()) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppIcon.entries.chunked(ICONS_PER_ROW).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                row.forEach { icon ->
                    val selected = icon == current
                    val drawable = remember(icon) { context.getDrawable(icon.iconRes)!!.mutate() }
                    val painter = remember(drawable) { DrawablePainter(drawable) }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                context.setAppIcon(icon)
                                current = icon
                                context.toast(MR.strings.requires_app_restart)
                            },
                    ) {
                        Image(
                            painter = painter,
                            contentDescription = icon.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(2.dp),
                        )
                    }
                }
            }
        }
    }
}

private const val ICONS_PER_ROW = 4

/** Draws a [Drawable] (including adaptive icons) without going through painterResource. */
private class DrawablePainter(private val drawable: Drawable) : Painter() {
    override val intrinsicSize: Size
        get() = Size(drawable.intrinsicWidth.toFloat(), drawable.intrinsicHeight.toFloat())

    override fun DrawScope.onDraw() {
        drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        drawable.draw(drawContext.canvas.nativeCanvas)
    }
}

private val StartupColors = listOf(
    0xFF0F0F10.toInt() to KMR.strings.pref_startup_color_mihori_black,
    0xFF0A1B2A.toInt() to KMR.strings.pref_startup_color_midnight,
    0xFF140A1F.toInt() to KMR.strings.pref_startup_color_purple,
    0xFF1A0A0A.toInt() to KMR.strings.pref_startup_color_red,
    0xFF000000.toInt() to KMR.strings.pref_startup_color_pure_black,
    0xFF1C1C1E.toInt() to KMR.strings.pref_startup_color_graphite,
)

private val DateFormats = listOf(
    "", // Default
    "MM/dd/yy",
    "dd/MM/yy",
    "yyyy-MM-dd",
    "dd MMM yyyy",
    "MMM dd, yyyy",
)
