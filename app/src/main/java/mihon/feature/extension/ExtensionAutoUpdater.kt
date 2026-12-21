package mihon.feature.extension

import eu.kanade.tachiyomi.extension.model.InstallStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * Installs extension updates one at a time, retrying transient failures (for example a dropped
 * connection) a few times before giving up on an extension.
 */
internal class ExtensionAutoUpdater(
    private val maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,
    private val retryDelayMs: (attempt: Int) -> Long = { DEFAULT_RETRY_DELAY_MS * it },
) {

    /**
     * @return the targets that could not be installed.
     */
    suspend fun <T> update(
        targets: List<T>,
        install: suspend (T) -> Flow<InstallStep>,
    ): List<T> {
        val failed = mutableListOf<T>()

        for (target in targets) {
            var installed = false
            for (attempt in 1..maxAttempts) {
                var lastStep: InstallStep? = null
                install(target).collect { lastStep = it }
                if (lastStep == InstallStep.Installed) {
                    installed = true
                    break
                }
                if (attempt < maxAttempts) {
                    delay(retryDelayMs(attempt))
                }
            }
            if (!installed) {
                failed += target
            }
        }

        return failed
    }

    companion object {
        const val DEFAULT_MAX_ATTEMPTS = 3
        const val DEFAULT_RETRY_DELAY_MS = 3_000L
    }
}
