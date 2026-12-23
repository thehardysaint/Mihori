package mihon.feature.profile

import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

/**
 * Reads and writes `profiles.json`. Writes are atomic: the new content goes to a temporary file,
 * is flushed to disk, then renamed over the old one, so a crash leaves the previous registry intact.
 */
class ProfileRegistry(private val directory: File) {

    sealed interface LoadResult {
        data object Missing : LoadResult
        data class Loaded(val state: ProfileRegistryState) : LoadResult
        data class Corrupt(val reason: String) : LoadResult
    }

    private val file: File
        get() = File(directory, FILE_NAME)

    fun read(): LoadResult {
        val target = file
        if (!target.isFile) return LoadResult.Missing
        return try {
            val state = json.decodeFromString<ProfileRegistryState>(target.readText())
            when {
                state.profiles.isEmpty() -> LoadResult.Corrupt("no profiles")
                state.profiles.none { it.id == state.activeProfileId } && state.active() == null ->
                    LoadResult.Corrupt("active profile is missing")
                else -> LoadResult.Loaded(state)
            }
        } catch (e: Exception) {
            LoadResult.Corrupt(e.message ?: "invalid registry")
        }
    }

    fun write(state: ProfileRegistryState) {
        directory.mkdirs()
        val tmp = File(directory, "$FILE_NAME.tmp")
        val bytes = json.encodeToString(state).toByteArray()
        FileOutputStream(tmp).use { out ->
            out.write(bytes)
            out.flush()
            out.fd.sync()
        }
        val target = file
        if (!tmp.renameTo(target)) {
            // Rename-over-existing is atomic on Android/Linux. This fallback only matters on
            // filesystems (e.g. Windows in unit tests) that refuse to replace a file.
            if (target.exists() && !target.delete()) {
                tmp.delete()
                error("Could not replace $FILE_NAME")
            }
            if (!tmp.renameTo(target)) {
                tmp.delete()
                error("Could not write $FILE_NAME")
            }
        }
    }

    /** Moves a corrupt registry aside instead of overwriting it, so it can be inspected later. */
    fun quarantine(timestamp: Long): File? {
        val target = file
        if (!target.isFile) return null
        val backup = File(directory, "$FILE_NAME.corrupt-$timestamp")
        return if (target.renameTo(backup)) backup else null
    }

    private companion object {
        const val FILE_NAME = "profiles.json"
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }
    }
}
