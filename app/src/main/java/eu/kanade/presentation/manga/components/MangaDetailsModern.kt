package eu.kanade.presentation.manga.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.HourglassDisabled
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.DetailsPageStyle
import eu.kanade.presentation.mihon.components.MihoriCard
import eu.kanade.presentation.mihon.components.MihoriChip
import eu.kanade.presentation.util.formatChapterNumber
import eu.kanade.tachiyomi.source.model.SManga
import exh.metadata.metadata.EHentaiSearchMetadata
import exh.metadata.metadata.MangaDexSearchMetadata
import exh.metadata.metadata.PururinSearchMetadata
import exh.metadata.metadata.RaisedSearchMetadata
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.domain.manga.interactor.FetchInterval
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import tachiyomi.domain.manga.model.MangaCover as DomainMangaCover

// KMK -->
/** Rating exposed by typed source metadata, or null when the source provides none. */
internal fun ratingOf(meta: RaisedSearchMetadata?): Float? = when (meta) {
    is MangaDexSearchMetadata -> meta.rating
    is EHentaiSearchMetadata -> meta.averageRating?.toFloat()
    is PururinSearchMetadata -> meta.averageRating?.toFloat()
    else -> null
}

/** Release year pill label, only when typed metadata provides a posting date (EHentai). */
internal fun yearOf(meta: RaisedSearchMetadata?): String? {
    val posted = (meta as? EHentaiSearchMetadata)?.datePosted ?: return null
    if (posted <= 0L) return null
    return Instant.ofEpochMilli(posted).atZone(ZoneId.systemDefault()).year.toString()
}

data class ModernStatCard(val value: String, val label: String)

internal fun buildModernStatCards(
    chaptersCount: Int,
    sourcesCount: Int?,
    rating: Float?,
    trackingProgressLabel: String?,
    chaptersLabel: String,
    sourcesLabel: String,
    ratingLabel: String,
    trackingLabel: String,
): List<ModernStatCard> = buildList {
    if (chaptersCount > 0) {
        add(ModernStatCard(chaptersCount.toString(), chaptersLabel))
    }
    if (sourcesCount != null && sourcesCount > 1) {
        add(ModernStatCard(if (sourcesCount >= 8) "$sourcesCount+" else sourcesCount.toString(), sourcesLabel))
    }
    if (rating != null) {
        add(ModernStatCard(String.format(Locale.US, "%.1f", rating), ratingLabel))
    }
    if (trackingProgressLabel != null) {
        add(ModernStatCard(trackingProgressLabel, trackingLabel))
    }
}

@Composable
fun ModernMangaInfoHeader(
    appBarPadding: Dp,
    manga: Manga,
    sourceName: String,
    isStubSource: Boolean,
    isSourceIncognito: Boolean,
    meta: RaisedSearchMetadata?,
    onCoverClick: () -> Unit,
    doSearch: (query: String, global: Boolean) -> Unit,
    librarySearch: (query: String) -> Unit,
    onSourceClick: () -> Unit,
    onCoverLoaded: (DomainMangaCover) -> Unit,
    coverRatio: MutableFloatState,
    parallaxOffset: () -> Float,
    modifier: Modifier = Modifier,
    // KMK -->
    variant: DetailsPageStyle = DetailsPageStyle.MODERN,
    // KMK <--
) {
    val usePanoramaCover by Injekt.get<UiPreferences>().usePanoramaCoverMangaInfo.collectAsState()
    val topAlignCover by Injekt.get<UiPreferences>().topAlignCover.collectAsState()
    // KMK -->
    val frostedChrome by Injekt.get<UiPreferences>().frostedChrome.collectAsState()
    // KMK <--

    // KMK -->
    when (variant) {
        DetailsPageStyle.HERO -> {
            Box(modifier = modifier) {
                val backdropColors = listOf(
                    Color.Transparent,
                    MaterialTheme.colorScheme.background,
                )
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(manga)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = { result ->
                        val image = result.result.image
                        coverRatio.floatValue = image.height.toFloat() / image.width
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .graphicsLayer {
                            translationY = parallaxOffset()
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = backdropColors,
                                    startY = size.height * 0.35f,
                                ),
                            )
                        }
                        .background(MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.4f))
                        .blur(if (frostedChrome) 16.dp else 12.dp)
                        .alpha(if (frostedChrome) 0.45f else 0.35f),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = appBarPadding + 24.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(modifier = Modifier.shadow(12.dp, RoundedCornerShape(16.dp))) {
                        MangaCover.Book(
                            modifier = Modifier.sizeIn(maxWidth = 140.dp),
                            data = ImageRequest.Builder(LocalContext.current)
                                .data(manga)
                                .crossfade(true)
                                .build(),
                            contentDescription = stringResource(MR.strings.manga_cover),
                            onClick = onCoverClick,
                            shape = RoundedCornerShape(16.dp),
                            onCoverLoaded = { mangaCover, result ->
                                val image = result.result.image
                                coverRatio.floatValue = image.height.toFloat() / image.width
                                onCoverLoaded(mangaCover)
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    MangaContentInfo(
                        title = manga.title,
                        author = manga.author,
                        artist = manga.artist,
                        status = manga.status,
                        sourceName = sourceName,
                        isStubSource = isStubSource,
                        isSourceIncognito = isSourceIncognito,
                        doSearch = doSearch,
                        librarySearch = librarySearch,
                        onSourceClick = onSourceClick,
                        modernPills = true,
                        extraPillLabel = yearOf(meta),
                    )
                }
            }
            return
        }
        DetailsPageStyle.DETAILED -> {
            // KMK -->
            val detailedBackground = MaterialTheme.colorScheme.background
            // KMK <--
            Column(modifier = modifier) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(manga)
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(MR.strings.manga_cover),
                    contentScale = ContentScale.Crop,
                    onSuccess = { result ->
                        val image = result.result.image
                        coverRatio.floatValue = image.height.toFloat() / image.width
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clickable(onClick = onCoverClick)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        detailedBackground,
                                    ),
                                    startY = size.height * 0.45f,
                                ),
                            )
                        },
                )
                Column(modifier = Modifier.padding(16.dp)) {
                    MangaContentInfo(
                        title = manga.title,
                        author = manga.author,
                        artist = manga.artist,
                        status = manga.status,
                        sourceName = sourceName,
                        isStubSource = isStubSource,
                        isSourceIncognito = isSourceIncognito,
                        doSearch = doSearch,
                        librarySearch = librarySearch,
                        onSourceClick = onSourceClick,
                        modernPills = true,
                        extraPillLabel = yearOf(meta),
                    )
                }
            }
            return
        }
        else -> Unit
    }
    // KMK <--

    Box(modifier = modifier) {
        val backdropColors = listOf(
            Color.Transparent,
            MaterialTheme.colorScheme.background,
        )
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(manga)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { result ->
                val image = result.result.image
                coverRatio.floatValue = image.height.toFloat() / image.width
            },
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    translationY = parallaxOffset()
                }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = backdropColors,
                            startY = size.height * 0.25f,
                        ),
                    )
                }
                .background(MaterialTheme.colorScheme.surfaceTint.copy(alpha = 0.4f))
                // KMK -->
                .blur(if (frostedChrome) 16.dp else 12.dp)
                .alpha(if (frostedChrome) 0.45f else 0.35f),
            // KMK <--
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = appBarPadding + 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = if (topAlignCover) Alignment.Top else Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .shadow(12.dp, RoundedCornerShape(16.dp))
                    .align(if (topAlignCover) Alignment.Top else Alignment.CenterVertically),
            ) {
                if (usePanoramaCover && coverRatio.floatValue <= RatioSwitchToPanorama) {
                    MangaCover.Panorama(
                        modifier = Modifier.sizeIn(maxHeight = 100.dp),
                        data = ImageRequest.Builder(LocalContext.current)
                            .data(manga)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(MR.strings.manga_cover),
                        onClick = onCoverClick,
                        onCoverLoaded = { mangaCover, result ->
                            val image = result.result.image
                            coverRatio.floatValue = image.height.toFloat() / image.width
                            onCoverLoaded(mangaCover)
                        },
                    )
                } else {
                    MangaCover.Book(
                        modifier = Modifier.sizeIn(maxWidth = 120.dp),
                        data = ImageRequest.Builder(LocalContext.current)
                            .data(manga)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(MR.strings.manga_cover),
                        onClick = onCoverClick,
                        shape = RoundedCornerShape(16.dp),
                        onCoverLoaded = { mangaCover, result ->
                            val image = result.result.image
                            coverRatio.floatValue = image.height.toFloat() / image.width
                            onCoverLoaded(mangaCover)
                        },
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                MangaContentInfo(
                    title = manga.title,
                    author = manga.author,
                    artist = manga.artist,
                    status = manga.status,
                    sourceName = sourceName,
                    isStubSource = isStubSource,
                    isSourceIncognito = isSourceIncognito,
                    doSearch = doSearch,
                    librarySearch = librarySearch,
                    onSourceClick = onSourceClick,
                    modernPills = true,
                    extraPillLabel = yearOf(meta),
                )
            }
        }
    }
}

@Composable
fun ModernMangaActionRow(
    favorite: Boolean,
    trackingCount: Int,
    trackingProgressLabel: String?,
    nextUpdate: Instant?,
    isUserIntervalMode: Boolean,
    status: Long,
    interval: Int,
    onAddToLibraryClicked: () -> Unit,
    onWebViewClicked: (() -> Unit)?,
    onWebViewLongClicked: (() -> Unit)?,
    onTrackingClicked: () -> Unit,
    onEditIntervalClicked: (() -> Unit)?,
    onEditCategory: (() -> Unit)?,
    onMergeClicked: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val libraryPreferences: LibraryPreferences = Injekt.get()
    val restrictions = libraryPreferences.autoUpdateMangaRestrictions.get()
    val notSkipCompleted =
        LibraryPreferences.MANGA_NON_COMPLETED !in restrictions || status != SManga.COMPLETED.toLong()
    val selectedInterval by remember(interval) { mutableIntStateOf(if (interval < 0) -interval else 0) }
    val nextUpdateDays = remember(nextUpdate, selectedInterval, notSkipCompleted) {
        if (nextUpdate != null && notSkipCompleted) {
            Instant.now().until(nextUpdate, ChronoUnit.DAYS).toInt().coerceAtLeast(0)
                .takeIf { selectedInterval != FetchInterval.MANUAL_DISABLE }
                ?: FetchInterval.MANUAL_DISABLE
        } else {
            null
        }
    }

    Row(
        modifier = modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ModernActionButton(
            title = stringResource(if (favorite) MR.strings.in_library else MR.strings.add_to_library),
            icon = {
                Icon(
                    imageVector = if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                )
            },
            // KMK -->
            containerColor = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.surface,
            // KMK <--
            onClick = onAddToLibraryClicked,
            onLongClick = onEditCategory,
            modifier = Modifier.weight(1.15f),
        )
        ModernActionButton(
            title = when (nextUpdateDays) {
                null -> stringResource(MR.strings.not_applicable)
                0 -> stringResource(MR.strings.manga_interval_expected_update_soon)
                FetchInterval.MANUAL_DISABLE -> stringResource(MR.strings.disabled)
                else -> pluralStringResource(MR.plurals.day, count = nextUpdateDays, nextUpdateDays)
            },
            icon = {
                Icon(
                    imageVector = if (nextUpdateDays == FetchInterval.MANUAL_DISABLE) {
                        Icons.Outlined.HourglassDisabled
                    } else {
                        Icons.Outlined.HourglassEmpty
                    },
                    contentDescription = null,
                )
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (isUserIntervalMode || nextUpdateDays?.let { it <= 1 } == true) {
                // KMK -->
                MaterialTheme.colorScheme.onSurface
                // KMK <--
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            onClick = { onEditIntervalClicked?.invoke() },
            modifier = Modifier.weight(0.85f),
        )
        ModernActionButton(
            title = if (trackingCount == 0) {
                stringResource(MR.strings.manga_tracking_tab)
            } else {
                pluralStringResource(MR.plurals.num_trackers, count = trackingCount, trackingCount)
            },
            subtitle = trackingProgressLabel,
            icon = {
                Icon(
                    imageVector = if (trackingCount == 0) Icons.Outlined.Sync else Icons.Outlined.Done,
                    contentDescription = null,
                )
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (trackingCount == 0) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                // KMK -->
                MaterialTheme.colorScheme.onSurface
                // KMK <--
            },
            onClick = onTrackingClicked,
            modifier = Modifier.weight(0.9f),
        )
        if (onWebViewClicked != null) {
            ModernActionButton(
                title = stringResource(MR.strings.action_web_view),
                icon = { Icon(imageVector = Icons.Outlined.Public, contentDescription = null) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onWebViewClicked,
                onLongClick = onWebViewLongClicked,
                modifier = Modifier.weight(0.9f),
            )
        }
        if (onMergeClicked != null) {
            ModernActionButton(
                title = stringResource(SYMR.strings.merge),
                icon = { Icon(imageVector = Icons.AutoMirrored.Outlined.CallMerge, contentDescription = null) },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                onClick = onMergeClicked,
                modifier = Modifier.weight(0.9f),
            )
        }
    }
}

@Composable
private fun ModernActionButton(
    title: String,
    icon: @Composable () -> Unit,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onLongClick: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides contentColor,
                content = icon,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.75f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ModernStatCardsRow(
    cards: List<ModernStatCard>,
    modifier: Modifier = Modifier,
) {
    if (cards.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        cards.forEach { card ->
            MihoriCard(modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = card.value,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = card.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun ModernReadingProgressCard(
    readCount: Int,
    totalCount: Int,
    currentChapterNumber: Double?,
    onContinueReading: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (totalCount <= 0) return
    MihoriCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(KMR.strings.reading_progress),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (readCount == 0 || currentChapterNumber == null) {
                    stringResource(KMR.strings.not_started)
                } else {
                    stringResource(KMR.strings.on_chapter, formatChapterNumber(currentChapterNumber))
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            LinearProgressIndicator(
                progress = { (readCount.toFloat() / totalCount).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.onSurface,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Text(
                text = stringResource(KMR.strings.chapters_read_of, readCount, totalCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onContinueReading,
                // KMK -->
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface,
                ),
                // KMK <--
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        if (readCount > 0) MR.strings.action_resume else MR.strings.action_start,
                    ),
                )
            }
        }
    }
}

@Composable
fun ModernChapterHeader(
    chapterCount: Int?,
    missingChapterCount: Int,
    enabled: Boolean,
    preferredLabel: String?,
    onPreferredClick: (() -> Unit)?,
    onJumpClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (chapterCount == null) {
                        stringResource(MR.strings.chapters)
                    } else {
                        pluralStringResource(MR.plurals.manga_num_chapters, count = chapterCount, chapterCount)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (missingChapterCount > 0) {
                    Text(
                        text = pluralStringResource(
                            MR.plurals.missing_chapters,
                            count = missingChapterCount,
                            missingChapterCount,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error.copy(alpha = DISABLED_ALPHA),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (preferredLabel != null && onPreferredClick != null) {
                MihoriChip(
                    label = stringResource(KMR.strings.preferred_source, preferredLabel),
                    selected = true,
                    onClick = onPreferredClick,
                )
            }
            MihoriChip(
                label = stringResource(KMR.strings.jump_to_chapter),
                selected = false,
                onClick = onJumpClick,
            )
        }
    }
}

@Composable
fun JumpToChapterDialog(
    onDismissRequest: () -> Unit,
    onJump: (Double) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(KMR.strings.jump_to_chapter)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text(stringResource(KMR.strings.jump_to_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    text.toDoubleOrNull()?.let(onJump)
                    onDismissRequest()
                },
            ) {
                Text(stringResource(KMR.strings.jump_to_chapter))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(MR.strings.action_cancel))
            }
        },
    )
}
// KMK <--
