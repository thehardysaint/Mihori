package mihon.feature.diagnostics

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test

class DiagnosticsTest {

    @Test
    fun `redacts bearer tokens`() {
        val output = DiagnosticsRedactor.redact("Authorization: Bearer abc123.def-456")
        output shouldNotContain "abc123"
        output shouldContain DiagnosticsRedactor.REDACTED
    }

    @Test
    fun `redacts github tokens`() {
        val output = DiagnosticsRedactor.redact("installed with ghp_1234567890abcdefghijklmnop")
        output shouldNotContain "ghp_1234567890"
    }

    @Test
    fun `redacts password assignments but keeps unrelated lines`() {
        val output = DiagnosticsRedactor.redact("password=hunter2\nuser=bob")
        output shouldNotContain "hunter2"
        output shouldContain "user=bob"
    }

    @Test
    fun `redacts credentials in urls`() {
        val output = DiagnosticsRedactor.redact("https://user:secret@example.com/path")
        output shouldNotContain "secret"
        output shouldContain "example.com/path"
    }

    @Test
    fun `redacts known secrets`() {
        val output = DiagnosticsRedactor.redact("value 0123456789abcdef", knownSecrets = listOf("0123456789abcdef"))
        output shouldBe "value [REDACTED]"
    }

    @Test
    fun `keeps ordinary text`() {
        DiagnosticsRedactor.redact("Download failed for chapter 12") shouldBe "Download failed for chapter 12"
    }

    @Test
    fun `report serializes with its uuid and category`() {
        val report = sampleReport()
        val encoded = Json.encodeToString(DiagnosticReport.serializer(), report)
        val decoded = Json.decodeFromString(DiagnosticReport.serializer(), encoded)
        decoded.reportUuid shouldBe report.reportUuid
        decoded.category shouldBe IssueCategory.DOWNLOAD
        decoded.device.abis shouldBe listOf("arm64-v8a")
    }

    @Test
    fun `markdown contains the report uuid and optional sections`() {
        val report = sampleReport(logs = "ERROR boom", lastCrash = "IllegalStateException")
        val markdown = report.toMarkdown()
        markdown shouldContain "Report UUID"
        markdown shouldContain report.reportUuid
        markdown shouldContain "Recent logs"
        markdown shouldContain "ERROR boom"
        markdown shouldContain "Last crash"
    }

    private fun sampleReport(logs: String? = null, lastCrash: String? = null) = DiagnosticReport(
        title = "Download stuck",
        description = "Downloads never finish",
        category = IssueCategory.DOWNLOAD,
        createdAt = "2026-12-21T12:00:00+01:00",
        device = DeviceSnapshot(
            appId = "app.mihori",
            appVersion = "1.0.0",
            buildType = "debug",
            commit = "abc123",
            androidVersion = "16",
            sdkInt = 36,
            manufacturer = "Google",
            model = "Pixel",
            device = "pixel",
            abis = listOf("arm64-v8a"),
            screenWidthDp = 411,
            screenHeightDp = 891,
            densityDpi = 420,
            memoryAvailableMb = 2048,
            memoryTotalMb = 8192,
            storageAvailableMb = 4096,
            storageTotalMb = 65536,
        ),
        appConfiguration = mapOf("Locale" to "en"),
        logs = logs,
        lastCrash = lastCrash,
    )
}
