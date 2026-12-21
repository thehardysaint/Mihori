package mihon.feature.diagnostics

import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.time.OffsetDateTime
import java.time.ZoneId

sealed interface SubmissionResult {
    data class Success(val reportId: String, val url: String, val submittedAt: String) : SubmissionResult
    data class Failure(val message: String) : SubmissionResult
}

/**
 * Sends a diagnostic report to the project's GitHub issue tracker, which doubles as the
 * receiving backend. The token is supplied at build time (`-PdiagnosticsGithubToken=...`)
 * and is never committed; without it the feature reports that it is not configured instead
 * of pretending to succeed.
 */
class DiagnosticsSubmitter(
    private val httpClient: OkHttpClient = Injekt.get<NetworkHelper>().client,
    private val token: String = BuildConfig.DIAGNOSTICS_GITHUB_TOKEN,
    private val repository: String = DIAGNOSTICS_REPOSITORY,
) {

    val isConfigured: Boolean get() = token.isNotBlank()

    suspend fun submit(report: DiagnosticReport): SubmissionResult = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext SubmissionResult.Failure(NOT_CONFIGURED)
        }
        try {
            withTimeout(SUBMIT_TIMEOUT_MS) {
                // Never file the same report twice, including after an interrupted upload.
                findExisting(report.reportUuid)?.let { return@withTimeout it }

                var lastError = "Unknown error"
                for (attempt in 1..MAX_ATTEMPTS) {
                    when (val result = createIssue(report)) {
                        is SubmissionResult.Success -> return@withTimeout result
                        is SubmissionResult.Failure -> lastError = result.message
                    }
                    delay(RETRY_DELAY_MS * attempt)
                }

                // The issue may exist even though the response was lost.
                findExisting(report.reportUuid) ?: SubmissionResult.Failure(lastError)
            }
        } catch (e: Exception) {
            SubmissionResult.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    private fun findExisting(uuid: String): SubmissionResult.Success? {
        val url = "https://api.github.com/search/issues".toHttpUrl().newBuilder()
            .addQueryParameter("q", "repo:$repository in:body \"$uuid\"")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .build()
        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val parsed = json.decodeFromString<SearchResponse>(response.body.string())
                parsed.items.firstOrNull()?.let {
                    SubmissionResult.Success("MIHORI-${it.number}", it.html_url, now())
                }
            }
        }.getOrNull()
    }

    private fun createIssue(report: DiagnosticReport): SubmissionResult {
        val payload = buildJsonObject {
            put("title", issueTitle(report))
            put("body", report.toMarkdown().take(MAX_BODY_CHARS))
            putJsonArray("labels") { add("diagnostics") }
        }.toString()

        val request = Request.Builder()
            .url("https://api.github.com/repos/$repository/issues")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                return SubmissionResult.Failure("HTTP ${response.code}: ${response.body.string().take(300)}")
            }
            val issue = json.decodeFromString<CreatedIssue>(response.body.string())
            SubmissionResult.Success("MIHORI-${issue.number}", issue.html_url, now())
        }
    }

    private fun issueTitle(report: DiagnosticReport): String {
        val category = report.category.name.lowercase().replaceFirstChar { it.uppercase() }
        return "[Diagnostics] $category: ${report.title.ifBlank { "report" }.take(80)}"
    }

    @Serializable
    private data class SearchResponse(val total_count: Int = 0, val items: List<SearchItem> = emptyList())

    @Serializable
    private data class SearchItem(val number: Int = 0, val html_url: String = "")

    @Serializable
    private data class CreatedIssue(val number: Int, val html_url: String)

    companion object {
        const val DIAGNOSTICS_REPOSITORY = "thehardysaint/Mihori"
        const val NOT_CONFIGURED = "Diagnostics submission is not configured in this build."

        private const val MAX_ATTEMPTS = 3
        private const val RETRY_DELAY_MS = 2_000L
        private const val SUBMIT_TIMEOUT_MS = 60_000L
        private const val MAX_BODY_CHARS = 60_000

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val json = Json { ignoreUnknownKeys = true }

        private fun now(): String = OffsetDateTime.now(ZoneId.systemDefault()).toString()
    }
}
