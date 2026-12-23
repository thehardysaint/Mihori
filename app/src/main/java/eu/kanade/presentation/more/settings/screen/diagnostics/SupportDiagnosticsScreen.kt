package eu.kanade.presentation.more.settings.screen.diagnostics

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.util.Screen
import mihon.feature.diagnostics.DiagnosticReport
import mihon.feature.diagnostics.IssueCategory
import tachiyomi.i18n.kmk.KMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

class SupportDiagnosticsScreen : Screen() {

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val navigator = LocalNavigator.currentOrThrow
        val uriHandler = LocalUriHandler.current
        val screenModel = rememberScreenModel {
            SupportDiagnosticsScreenModel(context.applicationContext)
        }
        val state by screenModel.state.collectAsState()

        Scaffold(
            topBar = {
                AppBar(
                    title = stringResource(KMR.strings.pref_category_support),
                    navigateUp = navigator::pop,
                )
            },
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = stringResource(KMR.strings.diagnostics_intro),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                if (!state.isConfigured) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                        ) {
                            Text(
                                text = stringResource(KMR.strings.diagnostics_not_configured),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = screenModel::setTitle,
                        label = { Text(stringResource(KMR.strings.diagnostics_title)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    OutlinedTextField(
                        value = state.description,
                        onValueChange = screenModel::setDescription,
                        label = { Text(stringResource(KMR.strings.diagnostics_description)) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item {
                    Text(
                        text = stringResource(KMR.strings.diagnostics_category),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IssueCategory.entries.forEach { category ->
                            FilterChip(
                                selected = state.category == category,
                                onClick = { screenModel.setCategory(category) },
                                label = { Text(stringResource(category.labelRes())) },
                            )
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = state.includeLogs,
                            onCheckedChange = screenModel::setIncludeLogs,
                        )
                        Text(
                            text = stringResource(KMR.strings.diagnostics_include_logs),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                item {
                    Card {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(KMR.strings.diagnostics_preview),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                TextButton(onClick = screenModel::toggleExpanded) {
                                    Text(
                                        stringResource(
                                            if (state.expanded) KMR.strings.diagnostics_hide else KMR.strings.diagnostics_show,
                                        ),
                                    )
                                }
                            }
                            Text(
                                text = diagnosticSummary(
                                    state = state,
                                    noData = stringResource(KMR.strings.diagnostics_no_data),
                                ),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                maxLines = if (state.expanded) Int.MAX_VALUE else 6,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                item {
                    Row(verticalAlignment = Alignment.Top) {
                        Checkbox(
                            checked = state.consent,
                            onCheckedChange = screenModel::setConsent,
                        )
                        Text(
                            text = stringResource(KMR.strings.diagnostics_consent),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }

                item {
                    Button(
                        onClick = screenModel::submit,
                        enabled = state.canSubmit,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(KMR.strings.diagnostics_submit))
                    }
                }

                // Without a submission token, the report can still be handed to GitHub for review.
                if (!state.isConfigured &&
                    state.consent &&
                    state.title.isNotBlank() &&
                    state.description.isNotBlank()
                ) {
                    item {
                        OutlinedButton(
                            onClick = { uriHandler.openUri(githubIssueUrl(screenModel.buildReport())) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(KMR.strings.diagnostics_open_on_github))
                        }
                    }
                }

                when (val submission = state.submission) {
                    SubmissionState.Idle -> {}
                    SubmissionState.Sending -> item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(KMR.strings.diagnostics_sending),
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                    is SubmissionState.Success -> item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = stringResource(KMR.strings.diagnostics_success),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(text = stringResource(KMR.strings.diagnostics_report_id, submission.reportId))
                                Text(text = stringResource(KMR.strings.diagnostics_submitted_at, submission.submittedAt))
                                TextButton(onClick = { uriHandler.openUri(submission.url) }) {
                                    Text(submission.url)
                                }
                            }
                        }
                    }
                    is SubmissionState.Error -> item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                        ) {
                            Text(
                                text = stringResource(KMR.strings.diagnostics_error, submission.message),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun diagnosticSummary(state: SupportDiagnosticsState, noData: String): String = buildString {
    state.device?.let { device ->
        appendLine("App: ${device.appId} ${device.appVersion} (${device.buildType}, ${device.commit})")
        appendLine("Android: ${device.androidVersion} (SDK ${device.sdkInt})")
        appendLine("Device: ${device.manufacturer} ${device.model} (${device.device})")
        appendLine("ABIs: ${device.abis.joinToString()}")
        appendLine("Screen: ${device.screenWidthDp}x${device.screenHeightDp} dp @ ${device.densityDpi} dpi")
        appendLine("Memory: ${device.memoryAvailableMb} MB free of ${device.memoryTotalMb} MB")
        appendLine("Storage: ${device.storageAvailableMb} MB free of ${device.storageTotalMb} MB")
    } ?: appendLine(noData)
    if (state.appConfiguration.isNotEmpty()) {
        appendLine()
        state.appConfiguration.forEach { (key, value) -> appendLine("$key: $value") }
    }
    appendLine()
    appendLine("Logs: ${state.logs?.let { "${it.length} chars" } ?: "not included"}")
    appendLine("Last crash: ${if (state.lastCrash != null) "included" else "none"}")
}

private const val MAX_ISSUE_URL_BODY = 5000

/** Pre-filled GitHub issue, used when no submission token is configured. */
private fun githubIssueUrl(report: DiagnosticReport): String {
    val markdown = report.toMarkdown()
    val body = if (markdown.length > MAX_ISSUE_URL_BODY) {
        markdown.take(MAX_ISSUE_URL_BODY) + "\n\n…(truncated)"
    } else {
        markdown
    }
    val category = report.category.name.lowercase().replaceFirstChar { it.uppercase() }
    val title = "[Diagnostics] $category: ${report.title.take(80)}"
    return "https://github.com/thehardysaint/Mihori/issues/new" +
        "?title=${Uri.encode(title)}&body=${Uri.encode(body)}"
}

private fun IssueCategory.labelRes() = when (this) {
    IssueCategory.CRASH -> KMR.strings.diagnostics_category_crash
    IssueCategory.PERFORMANCE -> KMR.strings.diagnostics_category_performance
    IssueCategory.SOURCE -> KMR.strings.diagnostics_category_source
    IssueCategory.DOWNLOAD -> KMR.strings.diagnostics_category_download
    IssueCategory.TRACKING -> KMR.strings.diagnostics_category_tracking
    IssueCategory.EXTENSION -> KMR.strings.diagnostics_category_extension
    IssueCategory.READING -> KMR.strings.diagnostics_category_reading
    IssueCategory.OTHER -> KMR.strings.diagnostics_category_other
}
