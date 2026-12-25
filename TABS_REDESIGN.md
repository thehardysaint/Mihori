# Mihori tabs redesign (v1.1.5) — plan for approval

Branch: `feat/tabs-redesign` (stacked on `main` at v1.1.4). No implementation code has been changed yet.

## 0. Design language (Apple-like, within Android)

The details page (`MangaScreen` / `eu.kanade.presentation.manga.MangaScreen`) already establishes the visual language: `haze` (`dev.chrisbanes.haze:haze` 1.7.2) with `HazeState` + `hazeSource` + `hazeEffect(HazeStyle(backgroundColor = Color.Transparent, tint = HazeDefaults.tint(...), blurRadius = 10.dp))`, plus `material-motion-compose-core` 2.0.1 and `compose-grid` 1.2.2 already on the classpath. The tabs will use this same machinery — no new dependencies.

Palette extracted from the attached mockups (adapted to light / dark / AMOLED via `MaterialTheme.colorScheme`, not hardcoded):

| Role | Mockup (dark) | Implementation |
|---|---|---|
| Accent | `#FF8A65` | `MaterialTheme.colorScheme.primary` tinted warm on the default/Monet theme; theme-aware everywhere else |
| Page background | `#121212` | `background` (AMOLED = black) |
| Elevated card | `#1C1C20` | `surfaceContainer` / `surfaceContainerLow` |
| Selected pill tint | `#5A3A2E` | `primary.copy(alpha = 0.20f)` over `surfaceContainerHigh` |
| Cover placeholder | `#3D2F38` | `surfaceTint.blend(surface)` (same as details hero) |
| Banner tint | `#3A2A24` | `primary.copy(alpha = 0.14f)` over `surfaceContainer` |
| 18+ pill | `#4A1C1C` | `error.copy(alpha = 0.18f)` + `error` text |
| Primary / secondary text | `#F2F2F2` / `#C9C9D1` | `onSurface` / `onSurfaceVariant` |

**Frosted / Apple-like surfaces**: `hazeEffect` on the bottom nav bar, headers, update banner, and "Continue reading" shelf when the custom app background or a blurred cover is behind them; opaque `surfaceContainer` cards when not (respecting `BackgroundPreferences.cardOpacity` and `LocalTopBarAlpha` / `LocalBottomBarAlpha`). Note: Android cannot reproduce iOS system chrome or spring physics exactly; this reproduces the *material and motion language* (translucent blur, soft elevation, generous radii, calm easing).

**Calm motion**: `spring(dampingRatio = 0.8f, stiffness = 220f)`-style selection pill slide via `animateFloatAsState` / `animateDpAsState` and `AnimatedContent`, with durations multiplied by `Context.animatorDurationScale` (or `0` when the system disables animations). Existing `TabFadeDuration = 200` and `DefaultNavigatorScreenTransition` stay untouched unless they conflict.

**Accessibility / themes**: all new text uses `stringResource` from `MR` / `SYMR` / `KMR` (base only); icons keep content descriptions; touch targets ≥ 48.dp; no text baked into images; `surfaceContainer` alpha floors preserved so large text stays readable; light, dark, AMOLED, and custom app background all supported. `NavigationRail` currently ignores `LocalBottomBarAlpha` — will be fixed so the custom background reaches tablets too.

## 1. Shared design language (Step 1)

New package `eu.kanade.presentation.mihon.components` (all Mihori additions wrapped in `// KMK -->` / `// KMK <--`, Mihori-only strings in `KMR`):

| Component | Purpose |
|---|---|
| `MihoriTopBar` | Reusable large-title top bar (title + optional count pill, search / filter / sort / overflow slots), frosted via `hazeEffect`, honoring `LocalTopBarAlpha` |
| `MihoriPillTabs` | Scrollable pill tab row with animated selected pill + count badge, used by Library categories and Browse sub-tabs |
| `MihoriChip` / `MihoriChipRow` | Calm filled/outlined filter chips with selected state |
| `MihoriSectionHeader` | Section title + optional count badge + trailing action |
| `MihoriCard` | Rounded (`20.dp`) elevated/frosted card with optional `hazeEffect` |
| `MihoriBadge` | Pill count badge, 18+ pill, error pill |
| `MihoriEmptyState` | Friendly illustration/icon + title + subtitle + optional action button |
| `MihoriNavigationBar` | Bottom bar with animated selection pill, Updates count badge, optional labels (`UiPreferences.bottomBarLabels`), `LocalBottomBarAlpha` |
| `MihoriNavigationRail` | Tablet/landscape rail styled consistently with the bottom bar |

`HomeScreen` swaps `NavigationBar`/`NavigationRail` items for the new ones without changing `TABS`, `TabOptions`, `onReselect`, `showBottomNav`, badges logic, or `AnimatedContent` navigation.

## 2. Tab sketches (matching the attached mockups)

### Library (`Library.png`)
```
┌────────────────────────────────────────────┐
│ Library (3)            [🔍] [≡] [⋮]        │  MihoriTopBar
│ [ Reading (1) ]  [ H | Reading  2 ]  →     │  scrollable pill category tabs + counts
│ ┌────────────────────────────────────────┐ │
│ │ [cover] Continue reading               │ │  horizontally swipeable shelf
│ │         The Last Adventurer      [▶]   │ │  from HistoryRepository + getNextUnread
│ │         Chapter [N] · [X]% read        │ │
│ │         ━━━━━━━──────────────────      │ │
│ └────────────────────────────────────────┘ │
│ [Unread] [Downloaded] [Started] [Completed]│  quick filter chips + sort control
│ ┌─────────┐ ┌─────────┐ ┌─────────┐       │
│ │119  ⚠   │ │ 12      │ │  3      │       │  rounded cover cards
│ │  Cover  │ │  Cover  │ │  Cover  │       │  pill unread badge, source/lang badge,
│ │         │ │         │ │         │       │  error badge (tap = explanation),
│ ├─────────┤ ├─────────┤ ├─────────┤       │  progress line, title below or band
│ │ The Last│ │ [Title] │ │ [Title] │       │  over cover (new appearance setting)
│ │ Advent..│ │  ═══    │ │         │       │
│ └─────────┘ └─────────┘ └─────────┘       │
│ [Library] [Updates n] [History] [Browse] [More] │ animated nav pill
└────────────────────────────────────────────┘
```
- Keeps: grouping/sorting (`LibrarySettingsDialog`), category persistence, adjust-able portrait/landscape grid columns (including dense 3-column), all display modes (CompactGrid, ComfortableGrid, CoverOnlyGrid, List, ComfortableGridPanorama), pull refresh / update library, multi-select + `LibraryBottomActionMenu`, and SY/KMK dialogs.
- **Continue reading shelf** is new UI over existing data: `GetHistory` / `HistoryWithRelations` + `ChapterGetNextUnread`, showing cover, title, chapter, progress (`lastPageRead`/`totalPages`), and a resume button calling `ReaderActivity.newIntent`. Hidden when there is no history or during selection/search; never mutates data.
- **Quick filter chips** map to the existing `LibraryPreferences.filterUnread()`, `filterDownloaded()`, `filterStarted()`, `filterCompleted()` tri-state settings (off → on → off), respecting `downloadedOnly`.
- **Sort control** displays the current sort string from `LibrarySort.Type`; opens the existing sort page of `LibrarySettingsDialog`.
- **Error badge** uses existing `GetLibraryUpdateErrorWithRelations` / error messages to show a tap-to-explain tooltip/dialog linking to `LibraryUpdateErrorScreen`.

### Browse (`Browse.png`)
```
┌────────────────────────────────────────────┐
│ Browse                    [🔍] [≡]         │
│ [Sources] [Feed] [Extensions (n)] [Migrate] │  fully readable pill tabs + count badge
│ ┌────────────────────────────────────────┐ │
│ │ [n] extension updates available   [View]│ │  banner → Extensions tab review
│ └────────────────────────────────────────┘ │
│ ┌────────────────────────────────────────┐ │
│ │ 🔍  Search for sources                 │ │  rounded source search field
│ └────────────────────────────────────────┘ │
│ [ Languages: All ▾ ]  [ 18+ shown ]        │  chips → existing settings
│ Last used                                  │  sticky header
│ ┌────────────────────────────────────────┐ │
│ │ [M] MangaDot   English 18+ [Latest] [📌]│ │  clean source cards + dividers
│ └────────────────────────────────────────┘ │
│ Pinned                                     │  sticky header
│ ┌────────────────────────────────────────┐ │
│ │ [A] Asura Scans  English    [Latest][📌]│ │
│ ├────────────────────────────────────────┤ │
│ │ [A] Atsumaru  English 18+  [Latest][📌]│ │
│ └────────────────────────────────────────┘ │
```
- Keeps `TabbedScreen` pager, `hideFeedTab`, `feedTabInFront`, `showExtension()` channel, NSFW-only toggles, filters, pin/long-press options, migration, feed, extension install/update/uninstall/trust.
- **"View" on the banner** opens the existing Extensions tab's "Updates pending" section (there is no separate extension-updates review screen in this codebase; creating one would change the nav/behavior).
- **Language chip** maps to `SourcePreferences.enabledLanguages` (opening existing `SourcesFilterScreen`) and the **18+ chip** to the existing ephemeral `nsfwOnly` toggle in `SourcesScreenModel` (NOT the global `showNsfwSource` parental control, which requires a restart).

### More (`More.png`)
```
┌────────────────────────────────────────────┐
│ ┌────────────────────────────────────────┐ │
│ │ ㊿  Mihori           [ Profile ] (empty)│ │  header card + marked empty slot
│ │     Version 1.1.5                      │ │  (future switcher, not built)
│ └────────────────────────────────────────┘ │
│ ┌──────────────────┐ ┌──────────────────┐ │
│ │⬇ Downloaded only│ │∞ Incognito       │ │  compact toggle tiles
│ │  Filters library │ │  Pauses history  │ │
│ └──────────────────┘ └──────────────────┘ │
│ Library                                    │  section header
│ ┌────────────────────────────────────────┐ │
│ │ ⬇ Download queue                (n) > │ │
│ │ 🏷 Categories                       > │ │
│ │ 📈 Statistics                       > │ │
│ │ !  Library update errors            (n)>│ │
│ └────────────────────────────────────────┘ │
│ Data                                       │
│ ┌────────────────────────────────────────┐ │
│ │ ▤ Data and storage                  > │ │
│ └────────────────────────────────────────┘ │
│ App                                        │
│ ┌────────────────────────────────────────┐ │
│ │ ⚙ Settings                          > │ │
│ │ ⓘ About                             > │ │
│ │ ? Help                              > │ │
│ └────────────────────────────────────────┘ │
│          “A perfect bite scene...”         │  existing DailyQuote
```
- **Duplicate-items investigation (source of truth)**: in the current v1.1.4 checkout, `MoreScreen.kt` contains **exactly one** `item { }` for each of Categories, Statistics, Library update errors and Data and storage — verified across all 28 local branches. There is no second `LazyColumn`, no loop, and only one caller (`MoreTab.kt:74`). "Data and storage" also appears in `SettingsMainScreen.kt:233` and as the title of `SettingsDataScreen.kt:109`, which can look like duplication when navigating from More into Settings. **Before redesigning More I will verify on the installed build; if the duplicate appears at runtime I will fix its source.** I will not invent a fake fix for a duplicate that isn't present.
- **Counts**: download queue count from `MoreScreenModel.downloadQueueState` (already exists); library update errors count from `GetLibraryUpdateErrors` / `GetLibraryUpdateErrorWithRelations` (new flow in `MoreScreenModel`), replacing the current subtitle-less row.
- **Empty `Profile` slot** is visual only (dashed pill, disabled, no click behavior) as requested.

### Updates & History (Step 5)
- Same `MihoriTopBar`, rounded thumbnails, sticky date headers (`DateHeading` / `ListGroupHeader`), clear read/downloaded indicators, and tab badges.
- Keep all existing swipe actions (`SwipeableActionsBox` + `getSwipeAction` in `UpdatesUiItem`), long-press/range selection, expandable groups, selection bars, dialogs, and History's filter/clear-history actions untouched.

## 3. Files to create / change (by step)

**Step 1 — shared design language + navigation**
- New: `app/src/main/java/eu/kanade/presentation/mihon/components/{MihoriDesignTokens,MihoriTopBar,MihoriPillTabs,MihoriChip,MihoriSectionHeader,MihoriCard,MihoriBadge,MihoriEmptyState,MihoriNavigationBar,MihoriNavigationRail}.kt`
- Change: `app/src/main/java/eu/kanade/tachiyomi/ui/home/HomeScreen.kt`, `presentation-core/src/main/java/tachiyomi/presentation/core/components/material/BackgroundBarAlpha.kt` (rail alpha, if needed), `i18n-kmk/.../base/strings.xml` (new labels only)
- Settings: `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt` + `SettingsAppearanceScreen.kt` — only the requested "title over cover" toggle; existing `bottomBarLabels` reused.

**Step 2 — Library**
- Change: `app/src/main/java/eu/kanade/tachiyomi/ui/library/LibraryTab.kt`, `LibraryScreenModel.kt` (continue-reading shelf state + error count), `app/src/main/java/eu/kanade/presentation/library/components/{LibraryContent,LibraryTabs,LibraryToolbar,LibraryPager,CommonMangaItem,LibraryBadges,LibraryCompactGrid,LibraryComfortableGrid,LibraryList}.kt`
- New: `app/src/main/java/eu/kanade/presentation/library/components/{ContinueReadingShelf,QuickFilterRow}.kt`

**Step 3 — Browse**
- Change: `app/src/main/java/eu/kanade/presentation/components/TabbedScreen.kt`, `app/src/main/java/eu/kanade/tachiyomi/ui/browse/BrowseTab.kt` (extension index for banner/review), `app/src/main/java/eu/kanade/presentation/browse/SourcesScreen.kt`, `.../browse/components/BaseSourceItem.kt`, `.../browse/ExtensionsScreen.kt`

**Step 4 — More**
- Change: `app/src/main/java/eu/kanade/presentation/more/MoreScreen.kt`, `LogoHeader.kt`, `app/src/main/java/eu/kanade/tachiyomi/ui/more/MoreTab.kt` (error count flow)

**Step 5 — Updates & History**
- Change: `app/src/main/java/eu/kanade/presentation/updates/UpdatesScreen.kt`, `.../updates/UpdatesUiItem.kt`, `app/src/main/java/eu/kanade/presentation/history/HistoryScreen.kt`, `.../history/components/HistoryItem.kt`

## 4. Risks, limits and things I will not silently skip

1. **No Android/iOS parity**: iOS blur/spring are approximated with `haze` + Compose easing; aggressive `hazeEffect` on scrolling lists can cost GPU. Mitigation: apply blur only to fixed chrome (nav bar, banner, shelf) and keep list items opaque; disable blur when `BackgroundPreferences.type == NONE` and no cover artwork is behind.
2. **Custom app background**: every new surface must honor `LocalTopBarAlpha`/`LocalBottomBarAlpha` and `withBackgroundAlpha`. NavigationRail currently does not; will be fixed.
3. **Performance**: several hundred library entries — all new rows stay in `LazyColumn`/`LazyVerticalGrid` with stable keys and `contentType`, no `LaunchedEffect` per item, no recomposition on scroll beyond the existing `animateItemFastScroll`. The "Continue reading" shelf reads an existing history flow once, not per item.
4. **Library filter chips** must not silently change tri-state filter semantics; each chip toggles the existing preference between its two user-facing states and respects `downloadedOnly`.
5. **Browse "18+ shown" chip** cannot be the global `showNsfwSource` toggle (it requires a restart and biometric auth); it will use the existing ephemeral `nsfwOnly` filter, which is what the mockup implies.
6. **Extension update banner** opens the existing Extensions tab's "Updates pending" section; there is no separate review screen to open without changing behavior.
7. **Duplicate More rows** are not present in current source; will verify on device before rewriting More.
8. **Settings surface area**: only one new setting ("Show title over cover"); everything else reuses existing preferences.
9. **Strings**: all new strings go to `i18n-kmk/.../base/strings.xml` (`KMR`); upstream `MR`/`SYMR` only reused, never edited.
10. **Verification limits**: I can verify builds, unit tests, and emulator visuals (light/dark/AMOLED if emulatable), but large-library scroll smoothness, `haze` GPU cost, and font scaling on your physical phone need your confirmation.

## 5. Execution order after approval

1. Shared components + navigation bar → `./gradlew.bat spotlessApply spotlessCheck :app:assembleDebug`, list changed files, note untested items.
2. Library → build, list changed files, note untested items.
3. Browse → build, list changed files, note untested items.
4. More (including duplicate check) → build, list changed files, note untested items.
5. Updates & History → build, list changed files, note untested items.
6. Final: full test suite, `assemblePreview`, emulator visual pass, bump to v1.1.5 and release on your go-ahead.
