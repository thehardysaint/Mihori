package eu.kanade.tachiyomi.crash

import android.content.Context
import java.io.File

/**
 * Keeps the last uncaught exception so the diagnostics screen can attach it to a report.
 */
object CrashStore {

    private fun file(context: Context) = File(context.cacheDir, "last_crash.txt")

    fun save(context: Context, throwable: Throwable) {
        runCatching {
            file(context).writeText(throwable.stackTraceToString())
        }
    }

    fun read(context: Context): String? = runCatching {
        file(context).takeIf { it.isFile }?.readText()
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}
