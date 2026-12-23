package eu.kanade.presentation.more.settings.screen.diagnostics

import android.content.Context
import androidx.compose.runtime.Immutable
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import kotlinx.coroutines.flow.update
import mihon.feature.diagnostics.DeviceSnapshot
import mihon.feature.diagnostics.DiagnosticReport
import mihon.feature.diagnostics.DiagnosticsCollector
import mihon.feature.diagnostics.DiagnosticsSubmitter
import mihon.feature.diagnostics.IssueCategory
import mihon.feature.diagnostics.SubmissionResult
import tachiyomi.core.common.util.lang.launchIO
import java.time.OffsetDateTime
import java.time.ZoneId

@Immutable
data class SupportDiagnosticsState(
    val title: String = "",
    val description: String = "",
    val category: IssueCategory = IssueCategory.OTHER,
    val includeLogs: Boolean = true,
    val device: DeviceSnapshot? = null,
    val appConfiguration: Map<String, String> = emptyMap(),
    val logs: String? = null,
    val lastCrash: String? = null,
    val expanded: Boolean = false,
    val consent: Boolean = false,
    val isConfigured: Boolean = true,
    val submission: SubmissionState = SubmissionState.Idle,
) {
    val canSubmit: Boolean
        get() = title.isNotBlank() &&
            description.isNotBlank() &&
            consent &&
            isConfigured &&
            submission !is SubmissionState.Sending
}

sealed interface SubmissionState {
    data object Idle : SubmissionState
    data object Sending : SubmissionState
    data class Success(val reportId: String, val url: String, val submittedAt: String) : SubmissionState
    data class Error(val message: String) : SubmissionState
}

class SupportDiagnosticsScreenModel(
    context: Context,
) : StateScreenModel<SupportDiagnosticsState>(SupportDiagnosticsState()) {

    private val collector = DiagnosticsCollector(context)
    private val submitter = DiagnosticsSubmitter()

    init {
        mutableState.update { it.copy(isConfigured = submitter.isConfigured) }
        screenModelScope.launchIO { refresh() }
    }

    private fun refresh() {
        val collected = collector.collect(mutableState.value.includeLogs)
        mutableState.update {
            it.copy(
                device = collected.device,
                appConfiguration = collected.appConfiguration,
                logs = collected.logs,
                lastCrash = collected.lastCrash,
            )
        }
    }

    fun setTitle(value: String) = mutableState.update { it.copy(title = value) }

    fun setDescription(value: String) = mutableState.update { it.copy(description = value) }

    fun setCategory(value: IssueCategory) = mutableState.update { it.copy(category = value) }

    fun setConsent(value: Boolean) = mutableState.update { it.copy(consent = value) }

    fun toggleExpanded() = mutableState.update { it.copy(expanded = !it.expanded) }

    fun setIncludeLogs(value: Boolean) {
        mutableState.update { it.copy(includeLogs = value) }
        screenModelScope.launchIO { refresh() }
    }

    /** Builds the redacted report exactly as it would be sent or reviewed on GitHub. */
    fun buildReport(): DiagnosticReport {
        val state = mutableState.value
        return DiagnosticReport(
            title = state.title.trim(),
            description = state.description.trim(),
            category = state.category,
            createdAt = OffsetDateTime.now(ZoneId.systemDefault()).toString(),
            device = state.device ?: collector.deviceSnapshot(),
            appConfiguration = state.appConfiguration,
            logs = if (state.includeLogs) state.logs else null,
            lastCrash = state.lastCrash,
        )
    }

    fun submit() {
        val state = mutableState.value
        if (!state.canSubmit) return
        mutableState.update { it.copy(submission = SubmissionState.Sending) }

        screenModelScope.launchIO {
            val report = buildReport()
            val result = submitter.submit(report)
            mutableState.update {
                it.copy(
                    submission = when (result) {
                        is SubmissionResult.Success ->
                            SubmissionState.Success(result.reportId, result.url, result.submittedAt)
                        is SubmissionResult.Failure -> SubmissionState.Error(result.message)
                    },
                )
            }
        }
    }
}
