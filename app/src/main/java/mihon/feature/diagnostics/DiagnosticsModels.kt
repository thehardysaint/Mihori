package mihon.feature.diagnostics

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class IssueCategory {
    CRASH,
    PERFORMANCE,
    SOURCE,
    DOWNLOAD,
    TRACKING,
    EXTENSION,
    READING,
    OTHER,
}

@Serializable
data class DeviceSnapshot(
    val appId: String,
    val appVersion: String,
    val buildType: String,
    val commit: String,
    val androidVersion: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val device: String,
    val abis: List<String>,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val densityDpi: Int,
    val memoryAvailableMb: Long,
    val memoryTotalMb: Long,
    val storageAvailableMb: Long,
    val storageTotalMb: Long,
)

@Serializable
data class DiagnosticReport(
    val reportUuid: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val category: IssueCategory,
    val createdAt: String,
    val device: DeviceSnapshot,
    val appConfiguration: Map<String, String> = emptyMap(),
    val logs: String? = null,
    val lastCrash: String? = null,
) {
    /** Issue body sent to the receiving backend. */
    fun toMarkdown(): String = buildString {
        appendLine("## ${title.ifBlank { "Diagnostic report" }}")
        appendLine()
        appendLine(description)
        appendLine()
        appendLine("**Category:** ${category.name}")
        appendLine("**Submitted:** $createdAt")
        appendLine("**Report UUID:** `$reportUuid`")
        appendLine()
        appendLine("### Device")
        appendLine("```")
        appendLine("App ID: ${device.appId}")
        appendLine("App version: ${device.appVersion} (${device.commit})")
        appendLine("Build type: ${device.buildType}")
        appendLine("Android: ${device.androidVersion} (SDK ${device.sdkInt})")
        appendLine("Device: ${device.manufacturer} ${device.model} (${device.device})")
        appendLine("ABIs: ${device.abis.joinToString()}")
        appendLine("Screen: ${device.screenWidthDp}x${device.screenHeightDp} dp @ ${device.densityDpi} dpi")
        appendLine("Memory: ${device.memoryAvailableMb} MB free of ${device.memoryTotalMb} MB")
        appendLine("Storage: ${device.storageAvailableMb} MB free of ${device.storageTotalMb} MB")
        appendLine("```")
        if (appConfiguration.isNotEmpty()) {
            appendLine()
            appendLine("### Configuration")
            appendLine("```")
            appConfiguration.forEach { (key, value) -> appendLine("$key: $value") }
            appendLine("```")
        }
        lastCrash?.let {
            appendLine()
            appendLine("### Last crash")
            appendLine("```")
            appendLine(it)
            appendLine("```")
        }
        logs?.let {
            appendLine()
            appendLine("### Recent logs")
            appendLine("```")
            appendLine(it)
            appendLine("```")
        }
    }
}
