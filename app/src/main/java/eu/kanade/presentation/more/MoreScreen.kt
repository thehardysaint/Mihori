package eu.kanade.presentation.more

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.GetApp
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.mihon.components.MihoriBadge
import eu.kanade.presentation.mihon.components.MihoriCard
import eu.kanade.presentation.mihon.components.MihoriSectionHeader
import eu.kanade.presentation.mihon.components.MihoriShapes
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import exh.pref.DelegateSourcePreferences
import exh.source.ExhPreferences
import tachiyomi.core.common.Constants
import tachiyomi.i18n.MR
import tachiyomi.i18n.kmk.KMR
import tachiyomi.i18n.sy.SYMR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    // SY -->
    showNavUpdates: Boolean,
    showNavHistory: Boolean,
    // SY <--
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    onClickSettings: () -> Unit,
    onClickAbout: () -> Unit,
    onClickBatchAdd: () -> Unit,
    onClickUpdates: () -> Unit,
    onClickHistory: () -> Unit,
    // KMK -->
    onClickLibraryUpdateErrors: () -> Unit,
    libraryUpdateErrorCount: Int = 0,
    // KMK <--
) {
    val uriHandler = LocalUriHandler.current
    // SY -->
    val exhPreferences = remember { Injekt.get<ExhPreferences>() }
    val delegateSourcePreferences = remember { Injekt.get<DelegateSourcePreferences>() }
    // SY <--

    Scaffold { contentPadding ->
        ScrollbarLazyColumn(
            // KMK: use contentPadding as preferable padding for ScrollbarLazyColumn when not using stickyHeader
            contentPadding = contentPadding,
        ) {
            item {
                LogoHeader()
            }
            item {
                // KMK -->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ToggleTile(
                        title = stringResource(MR.strings.label_downloaded_only),
                        subtitle = stringResource(MR.strings.downloaded_only_summary),
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        checked = downloadedOnly,
                        onCheckedChange = onDownloadedOnlyChange,
                        modifier = Modifier.weight(1f),
                    )
                    ToggleTile(
                        title = stringResource(MR.strings.pref_incognito_mode),
                        subtitle = stringResource(MR.strings.pref_incognito_mode_summary),
                        icon = {
                            Icon(
                                painter = rememberAnimatedVectorPainter(
                                    AnimatedImageVector.animatedVectorResource(R.drawable.anim_incognito),
                                    incognitoMode,
                                ),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        checked = incognitoMode,
                        onCheckedChange = onIncognitoModeChange,
                        modifier = Modifier.weight(1f),
                    )
                }
                // KMK <--
            }

            // SY -->
            if (!showNavUpdates || !showNavHistory) {
                item {
                    MihoriCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Column {
                            if (!showNavUpdates) {
                                MoreRow(
                                    title = stringResource(MR.strings.label_recent_updates),
                                    icon = { Icon(Icons.Outlined.NewReleases, null) },
                                    onClick = onClickUpdates,
                                )
                            }
                            if (!showNavUpdates && !showNavHistory) {
                                HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                            }
                            if (!showNavHistory) {
                                MoreRow(
                                    title = stringResource(MR.strings.label_recent_manga),
                                    icon = { Icon(Icons.Outlined.History, null) },
                                    onClick = onClickHistory,
                                )
                            }
                        }
                    }
                }
            }
            // SY <--

            item {
                MihoriSectionHeader(title = stringResource(KMR.strings.library_section))
            }
            item {
                val downloadQueueState = downloadQueueStateProvider()
                val pendingCount = when (downloadQueueState) {
                    DownloadQueueState.Stopped -> 0
                    is DownloadQueueState.Paused -> downloadQueueState.pending
                    is DownloadQueueState.Downloading -> downloadQueueState.pending
                }
                MihoriCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Column {
                        MoreRow(
                            title = stringResource(MR.strings.label_download_queue),
                            subtitle = when (downloadQueueState) {
                                DownloadQueueState.Stopped -> null
                                is DownloadQueueState.Paused -> {
                                    val pending = downloadQueueState.pending
                                    if (pending == 0) {
                                        stringResource(MR.strings.paused)
                                    } else {
                                        "${stringResource(MR.strings.paused)} • ${
                                            pluralStringResource(
                                                MR.plurals.download_queue_summary,
                                                count = pending,
                                                pending,
                                            )
                                        }"
                                    }
                                }
                                is DownloadQueueState.Downloading -> {
                                    pluralStringResource(
                                        MR.plurals.download_queue_summary,
                                        count = downloadQueueState.pending,
                                        downloadQueueState.pending,
                                    )
                                }
                            },
                            badge = pendingCount.takeIf { it > 0 },
                            icon = { Icon(Icons.Outlined.GetApp, null) },
                            onClick = onClickDownloadQueue,
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                        MoreRow(
                            title = stringResource(MR.strings.categories),
                            icon = { Icon(Icons.AutoMirrored.Outlined.Label, null) },
                            onClick = onClickCategories,
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                        MoreRow(
                            title = stringResource(MR.strings.label_stats),
                            icon = { Icon(Icons.Outlined.QueryStats, null) },
                            onClick = onClickStats,
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                        MoreRow(
                            title = stringResource(KMR.strings.option_label_library_update_errors),
                            badge = libraryUpdateErrorCount.takeIf { it > 0 },
                            icon = { Icon(Icons.Outlined.NewReleases, null) },
                            onClick = onClickLibraryUpdateErrors,
                        )
                    }
                }
            }

            item {
                MihoriSectionHeader(title = stringResource(KMR.strings.data_section))
            }
            item {
                MihoriCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Column {
                        MoreRow(
                            title = stringResource(MR.strings.label_data_storage),
                            icon = { Icon(Icons.Outlined.Storage, null) },
                            onClick = onClickDataAndStorage,
                        )
                        // SY -->
                        // KMK -->
                        if (exhPreferences.isHentaiEnabled.get() || delegateSourcePreferences.delegateSources.get()) {
                            // KMK <--
                            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                            MoreRow(
                                title = stringResource(SYMR.strings.eh_batch_add),
                                icon = { Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, null) },
                                onClick = onClickBatchAdd,
                            )
                        }
                        // SY <--
                    }
                }
            }

            item {
                MihoriSectionHeader(title = stringResource(KMR.strings.app_section))
            }
            item {
                MihoriCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Column {
                        MoreRow(
                            title = stringResource(MR.strings.label_settings),
                            icon = { Icon(Icons.Outlined.Settings, null) },
                            onClick = onClickSettings,
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                        MoreRow(
                            title = stringResource(MR.strings.pref_category_about),
                            icon = { Icon(Icons.Outlined.Info, null) },
                            onClick = onClickAbout,
                        )
                        HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
                        MoreRow(
                            title = stringResource(MR.strings.label_help),
                            icon = { Icon(Icons.AutoMirrored.Outlined.HelpOutline, null) },
                            onClick = { uriHandler.openUri(Constants.URL_HELP) },
                        )
                    }
                }
            }
            // KMK -->
            item {
                DailyQuote()
            }
            // KMK <--
        }
    }
}

// KMK -->
@Composable
private fun ToggleTile(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    MihoriCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            icon()
            Spacer(Modifier.size(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
        }
    }
}

@Composable
private fun MoreRow(
    title: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    subtitle: String? = null,
    badge: Int? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (badge != null) {
            MihoriBadge(count = badge, accent = true)
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
// KMK <--

// KMK -->
@Composable
fun DailyQuote() {
    val quote = remember { MihoriQuotes.forDate() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "\u201C$quote\u201D",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Mihori",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun DailyQuotePreview() {
    TachiyomiPreviewTheme {
        DailyQuote()
    }
}
// KMK <--
