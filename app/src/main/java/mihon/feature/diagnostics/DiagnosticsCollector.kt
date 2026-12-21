package mihon.feature.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.crash.CrashStore
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.util.Locale
import java.util.concurrent.TimeUnit

data class CollectedDiagnostics(
    val device: DeviceSnapshot,
    val appConfiguration: Map<String, String>,
    val logs: String?,
    val lastCrash: String?,
)

/**
 * Gathers focused, technically useful diagnostics. Nothing here needs a permission, and
 * everything that could contain user data is redacted before it is shown or sent.
 */
class DiagnosticsCollector(private val context: Context) {

    private val uiPreferences: UiPreferences = Injekt.get()
    private val basePreferences: BasePreferences = Injekt.get()

    fun collect(includeLogs: Boolean): CollectedDiagnostics = CollectedDiagnostics(
        device = deviceSnapshot(),
        appConfiguration = appConfiguration(),
        logs = if (includeLogs) recentLogs() else null,
        lastCrash = CrashStore.read(context)?.let(DiagnosticsRedactor::redact),
    )

    fun deviceSnapshot(): DeviceSnapshot {
        val configuration = context.resources.configuration
        val memory = memoryInfo()
        val storage = storageInfo()
        return DeviceSnapshot(
            appId = BuildConfig.APPLICATION_ID,
            appVersion = BuildConfig.VERSION_NAME,
            buildType = BuildConfig.BUILD_TYPE,
            commit = BuildConfig.COMMIT_SHA,
            androidVersion = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            device = Build.DEVICE,
            abis = Build.SUPPORTED_ABIS.toList(),
            screenWidthDp = configuration.screenWidthDp,
            screenHeightDp = configuration.screenHeightDp,
            densityDpi = configuration.densityDpi,
            memoryAvailableMb = memory.first,
            memoryTotalMb = memory.second,
            storageAvailableMb = storage.first,
            storageTotalMb = storage.second,
        )
    }

    fun appConfiguration(): Map<String, String> = mapOf(
        "Locale" to Locale.getDefault().toLanguageTag(),
        "Theme mode" to uiPreferences.themeMode.get().name,
        "App theme" to uiPreferences.appTheme.get().name,
        "Sandbox extensions" to basePreferences.sandboxExtensions.get().toString(),
        "Automatic extension updates" to basePreferences.autoUpdateExtensions.get().toString(),
        "Extension installer" to basePreferences.extensionInstaller.get().name,
    )

    /** The app's own recent error logs. On modern Android the process can only read its own entries. */
    fun recentLogs(maxChars: Int = MAX_LOG_CHARS): String? = runCatching {
        val process = ProcessBuilder("logcat", "-d", "-t", "400", "-v", "threadtime", "*:E")
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        process.waitFor(10, TimeUnit.SECONDS)
        DiagnosticsRedactor.redact(output.take(maxChars))
            .takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun memoryInfo(): Pair<Long, Long> {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        return info.availMem / MB to info.totalMem / MB
    }

    private fun storageInfo(): Pair<Long, Long> {
        val stats = StatFs(context.filesDir.path)
        return stats.availableBytes / MB to stats.totalBytes / MB
    }

    private companion object {
        const val MB = 1024L * 1024L
        const val MAX_LOG_CHARS = 40_000
    }
}
