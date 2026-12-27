# Mihori details screen redesign (v1.1.6) — plan for approval

Branch: `feat/details-redesign` (from `main` at v1.1.5). No app code has been changed yet.

## 0. What exists today (verified in source)

- **Two presentation impls** in `app/src/main/java/eu/kanade/presentation/manga/MangaScreen.kt` (1,439 lines): `MangaScreenSmallImpl` (single `LazyColumn` + `PullRefresh` + `VerticalFastScroller`, draggable Start FAB, toolbar title/background alpha driven by first-item visibility) and `MangaScreenLargeImpl` (**tablet two-pane already exists**: `TwoPanelBox`, info column left, chapters right). Both share `MangaInfoBox`, `MangaActionRow`, `ExpandableMangaDescription`, `ChapterHeader`, `sharedChapterItems`, and the FAB.
- **Header** (`components/MangaInfoHeader.kt`): blurred cover backdrop (`AsyncImage` + `blur(7.dp)` + `alpha(0.2f)` + vertical gradient), small variant cover ≤100.dp with `MangaContentInfo` (title/author/artist/status+source rows, KMK panorama/top-align prefs), large variant centered. Toolbar (`MangaToolbar.kt`) fades title/background by scroll; no parallax.
- **Action row**: weight-1 icon+label buttons — Add to library/category (long-press), Fetch interval (the "N/A" button), Tracking (count only), WebView (if HTTP source), Merge (SY, when not in overflow). Tracking *state* in `State.Success` is only `trackingCount` + `hasLoggedInTrackers`; actual `Track` objects (score, `lastChapterRead`, status) are fetched on demand by the track dialog.
- **Rating**: no rating on `MangaContentInfo`. Ratings exist only inside SY metadata adapters (`EHentaiDescription`, `MangaDexDescription`, `PururinDescription` legacy AndroidViews) via `State.meta: RaisedSearchMetadata?`. There is **no unified rating/views/year API** (MangaDex meta has `rating: Float?`; EH/Pururin have `averageRating`; views don't exist as a typed field anywhere).
- **Description**: `ExpandableMangaDescription` already has a gradient scrim + animated caret, notes section, markdown rendering, and genre chips (expanded = `FlowRow`/`NamespaceTags`, collapsed = single-line `LazyRow`). Chip tap opens a menu (Search / Global search / Copy).
- **Suggestions**: two systems — Mihori "Suggestions" (`RelatedMangasRow`, inline or button by prefs) and SY "See Recommendations" button / overflow item. Page previews (SY) also live here.
- **Chapters**: `sharedChapterItems` renders `state.chapterListItems` (processed = filtered + sorted `processedChapters` with `MissingCount` separators). Keys `"chapter-${id}"`, contentType `CHAPTER`. Rows (`MangaChapterListItem`) show unread dot, bookmark, date, page progress, scanlator/source, `ChapterDownloadIndicator`, swipe actions (`SwipeableActionsBox`, actions from `LibraryPreferences.chapterSwipeStart/EndAction`), long-press selection with range select, bottom action menu, pull-to-refresh, draggable Start/Resume FAB (`UiPreferences.readButtonPosition`).
- **Merged chapters**: `MangaScreenModel` already dedupes via `GetMergedChaptersByMangaId` (`dedupe=true`, modes: none / priority / most-chapters / highest-number from `MergedMangaReference.chapterSortMode`). Duplicates still reach the UI when the mode is `NONE`, for unrecognized chapter numbers (`< 0` always kept), same-source duplicates (`dedupeByPriority` allows them), or non-merged titles with duplicate entries. **Preferred source already exists as a concept**: `MergedMangaReference.chapterPriority` (lower = preferred, edited by drag order in `EditMergedSettingsDialog`); fallback global order is `SourcePreferences.sourceOrder` (`SourceOrder`).
- **Theme**: cover-tint toggle already exists (`UiPreferences.themeCoverBased`, default on) with cover-based palette (`seedColor` from `MangaScreenModel`). Details-specific prefs live in `UiPreferences` (`usePanoramaCoverMangaInfo`, `topAlignCover`, expand-related settings) and are surfaced in Settings → Appearance → "Manga info" group (`getMangaInfoThemeGroup`).
- **Custom app background**: the details page is wrapped by the global integration in `TachiyomiTheme`/`setComposeContent` like every screen; the header backdrop sits above it. New components must use `surfaceContainer*` colors (which go translucent with the background alpha) and `LocalTopBarAlpha`, never opaque page backgrounds.
- **No jump-to-chapter exists** anywhere; `chapterListState` is only used for toolbar alpha + FAB expansion.

## 1. Layout sketch (Modern style, phone portrait)

```
┌──────────────────────────────────────────────┐
│ ←                    ⬇  ≡        ⋮            │  collapsing toolbar (existing alpha logic)
│ ╔══════════════════════════════════════════╗ │
│ ║ [cover]    The Last Adventurer           ║ │  stronger blurred backdrop (blur 18dp,
│ ║  120dp     Blue Lobster, D-Dart          ║ │  alpha .35, parallax via scroll offset),
│ ║  shadow    Art: Salty Dog                ║ │  larger cover, soft shadow,
│ ║            [Completed] [2024?] [Atsumaru]║ │  status/source/year as pills (only real data)
│ ╚══════════════════════════════════════════╝ │
│ ┌─────────────┐ ┌──────────┐ ┌───────────┐   │
│ │ ♥ Add to    │ │ ⟳ Track- │ │ 🌐 Web-   │   │  filled primary + tonal buttons;
│ │   library   │ │  ing · 8  │ │  View     │   │  tracking shows score/progress chip
│ └─────────────┘ └──────────┘ └───────────┘   │
│ ┌─────┐ ┌─────┐ ┌───────┐ ┌───────┐         │
│ │ 851 │ │ 8+  │ │ 7.2 ★ │ │Reading│         │  stat cards (only existing data — §4)
│ │Chap.│ │Srces│ │Rating │ │  62%  │         │
│ └─────┘ └─────┘ └───────┘ └───────┘         │
│ ┌────────────────────────────────────────┐  │
│ │ Reading progress                       │  │  progress card
│ │ Chapter 512 · 62% read                 │  │  (read/total, bar)
│ │ ━━━━━━━━━━━━━━━─────────────           │  │
│ │ [      ▶ Continue reading      ]       │  │
│ └────────────────────────────────────────┘  │
│ [Series description, 3 lines fading out…]  │  soft fade + Read more/less
│ Read more                                  │  (reuses existing expand logic)
│ [Manhwa] [Action] [Adventure] [Drama] →    │  scrollable genre chips;
│                                            │  tap = search genre, long-press = menu
│ Suggestions                                │  refined existing row (unchanged data)
│ [cover][cover][cover][cover] →             │
│ 851 chapters · 8+ sources                  │  chapter header (existing, restyled)
│ [Preferred: Asura] [Jump to…]              │  preferred-source chip + jump control
│ ● Chapter 512                              │  group row: dot=unread state,
│   Asura · Delta · Flame +2        ⬇  ⌄    │  source pills, download btn, expand
│   └ Asura (preferred)     2/2/26    ⬇     │  expanded: per-source rows reusing
│   └ Delta                 4/29/26   ⬇     │  MangaChapterListItem (swipe/download)
│ ● Chapter 511 · Page 12                    │  partially-read state
│   3 sources · opens Asura         ⬇        │
│ ○ Chapter 510 (all read, dimmed)           │
│                                          [▶]│  existing Start/Resume FAB (unchanged)
└──────────────────────────────────────────────┘
```

Tablet / landscape (`MangaScreenLargeImpl`, already two-pane): left pane gets the modern header card, action row, stat cards, progress card, description and genres; right pane keeps related mangas + chapter header + grouped chapter list. No new navigation behavior.

## 2. Design decisions

1. **Style switch at the dispatcher**: `UiPreferences.detailsPageStyle: DetailsPageStyle { MODERN (default), CLASSIC }`. Classic keeps today's `MangaInfoBox`/`MangaActionRow`/`ExpandableMangaDescription`/`sharedChapterItems` path **byte-for-byte** (both impls). Modern uses new components in both impls. This is the rollback; no code is deleted.
2. **Header**: stronger backdrop (blur 18.dp, alpha 0.35, gradient from 35% height, `hazeSource` already on the Scaffold — backdrop parallax by translating the image by `firstVisibleItemScrollOffset * 0.3` px clamped, read in draw phase). Cover 120.dp, `RoundedCornerShape(16.dp)`, soft shadow via `shadow(12.dp, ...)`. Title/authors keep existing click/long-press search semantics. Status pill + source pill (source tap keeps `onSourceClick`); year pill only if a typed year exists (see §4).
3. **Action row**: filled `Button` (primary) for Add to library / In library (long-press still edits categories), tonal `FilledTonalButton`s for Interval, Tracking, WebView, Merge — same callbacks, same visibility rules. Tracking button subtitle shows the first supported track's score/progress (new `State.tracks` below) when present.
4. **Stat cards**: `LazyRow`→`Row` of compact cards showing **only data that exists**: Chapters (processed count), Sources (`mergedData.sources.size`, only when merged), Rating (only when `state.meta` exposes one — MangaDex `rating`, EH/Pururin `averageRating`, formatted 0–10), Tracking (highest `lastChapterRead` progress when any track exists). No Views card (no typed field; EH `favorites` is not views and will not be mislabeled). Cards hidden individually when data is absent.
5. **Reading progress card**: from `state.chapters`/`processedChapters` — current chapter = first unread (existing `getNextUnread` logic via `onContinueReading` callback reuse), read/total counts, `LinearProgressIndicator`, Continue button calls the existing `onContinueReading`. Shown only for favorites with any progress or any chapters; hidden for from-source empty states.
6. **Description/genres**: reuse `ExpandableMangaDescription` machinery, restyle collapsed state to always show the scrollable chip row; chip tap = `onTagSearch` (genre search), long-press = existing menu (global search/copy). Fade + "Read more/less" text button replaces caret-only affordance (caret kept as icon).
7. **Grouped chapter list (presentation only)**:
   - Build in `remember(chapterListItems)`: iterate items in display order; `MissingCount` stays its own row; `ChapterList.Item`s group by `chapterNumber` when `chapterNumber >= 0`, else singleton groups keyed by chapter id. Group order = first appearance. O(n), stable keys `group-<number>` / `chapter-<id>`.
   - Group header row: unread dot (any unread), title (existing `display_mode_chapter` formatting or first entry's name), subtitle (preferred entry's date · "N sources · opens X" when >1, mirrors mockup), source pills (max 3 names + "+n"), download indicator for the preferred entry, expand chevron when >1 entries. Read state: all read = dimmed; any partially-read (`lastPageRead > 0 && !read`) shows page progress text.
   - Preferred entry = lowest `chapterPriority` (via `mergedData.references` lookup by mangaId → source order), fallback first entry; for non-merged titles the only entry. Tie-break by existing list order. **No changes to `GetMergedChaptersByMangaId`, dedupe modes, or `MergedSource`.**
   - Expanded group: existing `MangaChapterListItem` per entry (title = source name/scanlator, swipe actions, download indicator, click opens that chapter). Expansion state: `rememberSaveable` set of group keys.
   - Selection: group long-press selects **all** entries in the group (`onChapterSelected` per entry); group tap in selection mode toggles all (select if any unselected, else deselect all); single-entry groups behave exactly as today. Bottom action menu unchanged.
   - Swipe on group header applies to the preferred entry (documented limitation; per-source swipe available when expanded).
   - **Jump to…**: dialog with a numeric field; target group found by chapter number (exact, else nearest below); scrolls via `chapterListState.animateScrollToItem(headerItemCount + groupLazyIndex)` where the same `remember` pass records each group's lazy index (info items counted as emitted). Hidden in selection mode.
8. **Suggestions**: keep `RelatedMangasRow` + titles; restyle cards to rounded covers with title below (existing `MangaItem` in `RelatedMangasRow.kt`, minimal touch).
9. **Cover tint**: reuse existing `themeCoverBased` (seed color) — no new toggle; the Appearance entry description will mention it drives details accents too.
10. **Adaptive**: modern components used in both small and large impls; large impl keeps `TwoPanelBox`.

## 3. Files to create / change (after approval)

**New**
- `app/src/main/java/eu/kanade/presentation/manga/components/MangaDetailsModern.kt` — modern header (backdrop+cover+title+pills), stat cards, progress card, modern action row, genre chip row.
- `app/src/main/java/eu/kanade/presentation/manga/components/GroupedChapterList.kt` — grouping builder (pure function over `List<ChapterList>`), group header row, expanded source rows, jump-to dialog. Pure grouping function gets a JVM unit test (`GroupedChapterListTest`) with 800+ synthetic chapters across many sources.

**Changed**
- `app/src/main/java/eu/kanade/domain/ui/UiPreferences.kt` — `detailsPageStyle` enum preference (KMK).
- `app/src/main/java/eu/kanade/presentation/more/settings/screen/SettingsAppearanceScreen.kt` — "Details page style" segmented selector in the Manga info group (KMK).
- `app/src/main/java/eu/kanade/tachiyomi/ui/manga/MangaScreenModel.kt` — additive only: expose `tracks: ImmutableList<Track>` in `State.Success` from the existing `observeTrackers()` subscription (already fetches `GetTracks.subscribe`).
- `app/src/main/java/eu/kanade/presentation/manga/MangaScreen.kt` — dispatcher/style plumbing: both impls take `detailsStyle`; Modern branch swaps info/action/description/chapter items for modern components; Classic untouched. FAB, toolbar, dialogs, bottom menu unchanged.
- `app/src/main/java/eu/kanade/presentation/manga/components/MangaInfoHeader.kt` — only additive: expose `MangaSummary` parameters if needed for the modern description (prefer no change; modern description wrapper lives in the new file).
- `i18n-kmk/src/commonMain/moko-resources/base/strings.xml` — new Mihori strings only (style names, stat labels, progress card, jump-to, group subtitles, preferred-source text).

**Explicitly not touched**: `GetMergedChaptersByMangaId`, `MergedSource`, SQLDelight schema/mappers, `ChapterList` model, reader/navigation, download/update logic, `MangaChapterListItem` internals (reused as-is for expanded rows).

## 4. Data honesty notes (stat cards)

- **Rating**: shown only when typed metadata provides it (MangaDex `rating`, EH/Pururin `averageRating` via `state.meta` cast in presentation — `exh.metadata.metadata.*` classes; formatting matches `MetadataUIUtil` 0–10 scale where applicable). Otherwise the card is omitted.
- **Views**: no typed field exists on any metadata class → **no Views card** (the mockup's "986.1K Views" cannot be shown without inventing data). EH `favorites` will not be relabeled as views.
- **Year**: no typed year on `Manga`/`SManga` → year pill shown only for EH metadata (`datePosted` year) when present; otherwise omitted. `dateAdded` is library-add time, never shown as release year.
- **Sources count**: `mergedData.sources.size` for merged titles; single-source titles show the source name pill instead of a count card.

## 5. Risks

1. **Grouping semantics**: chapter numbers are `Double` (`10.0` vs `10.5` vs specials like `10.1`); grouping key must use exact value equality with the `>= 0` recognized-number rule already used by dedupe. Titles displayed as numbers (`CHAPTER_DISPLAY_NUMBER`) group cleanly; name-display titles group by number but show the preferred entry's name.
2. **Selection/scroll indices**: `toggleSelection` uses positions in `processedChapters`; grouped presentation must map group operations to per-entry callbacks only (no model changes) to avoid range-selection regressions. Jump-to index math must count emitted lazy items (info items vary: metadata, related, previews) — computed in the same pass that builds groups, unit-tested.
3. **Performance with 800+ chapters × many sources**: grouping is O(n) in `remember`; collapsed groups compose one row each; expanded-group source rows compose only when open. Risk is recomposition churn from `expandedState` changes — mitigated by keyed `rememberSaveable` set and passing stable lambdas. Will verify with a synthetic-data unit test + emulator scroll (no real 800-chapter merged title available here — see §6).
4. **Two impls duplication**: small/large already duplicate Scaffold/FAB wiring; modern components are shared so both impls stay consistent, but Classic must remain untouched — guarded by the style branch and a Classic smoke check.
5. **Haze cost**: backdrop already uses `blur()`; increasing radius/alpha is GPU-only on the header item (not per-row). Parallax offset read from `firstVisibleItemScrollOffset` must stay in draw phase (`derivedStateOf`) to avoid recomposing the header content per scroll frame.
6. **Custom app background**: modern cards use `surfaceContainer*` (alpha-aware); the blurred-cover backdrop covers the custom background in the header area by design (mockup parity) — page background still shows through below the header.
7. **Merged-source genre search**: tapping a genre on a merged title goes through existing `performGenreSearch` fallback (global search) when no browse screen is in the stack — unchanged behavior, noted not fixed here.
8. **Accessibility**: new icon-only controls (download on group row, expand chevron, jump button) get content descriptions from existing MR strings; group rows merge semantics so screen readers announce chapter + source count.

## 6. Verification plan (after approval, per step)

1. Grouping unit tests (synthetic 800+ chapters, many sources, unrecognized numbers, missing-count separators).
2. `spotlessApply` → `spotlessCheck` → `:app:assembleDebug` → `:app:testDebugUnitTest` at each step.
3. Emulator: Classic vs Modern toggle in Appearance, light/dark themes, details page with/without merged title (emulator library is empty — merged/grouped visuals will be limited; **not testable here**: real 800-chapter merged title scroll performance, tracking score display with a logged-in tracker, EH/MangaDex rating cards with live metadata).

## 7. Post-plan addition (already fixed, separate commit `81741dc11`)

The custom app background changer was broken in v1.1.5 and is fixed on this branch, verified on the emulator end-to-end (settings → Pick image → preview → global background on Library, no restart):

1. Switching type to Image never revealed the "Pick image" button: the settings `LazyColumn` cached item compositions that read `preferences.type.get()` directly. Type/scope are now snapshot state (`bgType`/`bgScope`) in `BackgroundSettingsScreen`.
2. A successful import deleted itself: every import writes `backgrounds/background.jpg`, and the settings screen deleted the "previous" path (the same file) right after importing. The previous file is now deleted only when the path actually changed, and the picked media type (Image/GIF) is applied on success.
