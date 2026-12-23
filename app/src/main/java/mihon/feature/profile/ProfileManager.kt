package mihon.feature.profile

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.work.WorkManager
import java.io.File
import java.util.UUID

/**
 * Create / rename / delete / switch profiles. A switch writes the new active id and restarts the
 * process, because the database and preference singletons are created once at startup.
 */
object ProfileManager {

    sealed interface Result {
        data object Success : Result
        data class Failure(val reason: FailureReason) : Result
    }

    enum class FailureReason { REGISTRY, EMPTY_NAME, DUPLICATE_NAME, NOT_FOUND, ACTIVE, DEFAULT, LAST }

    fun state(context: Context): ProfileRegistryState? =
        (ProfileRegistry(context.filesDir).read() as? ProfileRegistry.LoadResult.Loaded)?.state

    fun create(context: Context, name: String, color: Int): Result {
        val state = state(context) ?: return Result.Failure(FailureReason.REGISTRY)
        val clean = sanitizeProfileName(name) ?: return Result.Failure(FailureReason.EMPTY_NAME)
        if (!isProfileNameAvailable(clean, state.profiles)) {
            return Result.Failure(FailureReason.DUPLICATE_NAME)
        }
        val profile = Profile(
            id = UUID.randomUUID().toString(),
            name = clean,
            color = color,
            createdAt = System.currentTimeMillis(),
        )
        return write(context, state.copy(profiles = state.profiles + profile))
    }

    fun rename(context: Context, id: String, name: String): Result {
        val state = state(context) ?: return Result.Failure(FailureReason.REGISTRY)
        val clean = sanitizeProfileName(name) ?: return Result.Failure(FailureReason.EMPTY_NAME)
        if (state.profiles.none { it.id == id }) return Result.Failure(FailureReason.NOT_FOUND)
        if (!isProfileNameAvailable(clean, state.profiles, excludingId = id)) {
            return Result.Failure(FailureReason.DUPLICATE_NAME)
        }
        return write(
            context,
            state.copy(profiles = state.profiles.map { if (it.id == id) it.copy(name = clean) else it }),
        )
    }

    fun delete(context: Context, id: String): Result {
        val state = state(context) ?: return Result.Failure(FailureReason.REGISTRY)
        val profile = state.profiles.firstOrNull { it.id == id }
            ?: return Result.Failure(FailureReason.NOT_FOUND)
        if (profile.isDefault) return Result.Failure(FailureReason.DEFAULT)
        if (state.activeProfileId == id) return Result.Failure(FailureReason.ACTIVE)
        if (state.profiles.size <= 1) return Result.Failure(FailureReason.LAST)

        // Remove the profile's app-private data first; SAF downloads are kept on purpose.
        deleteProfileFiles(context, profile)
        return write(context, state.copy(profiles = state.profiles.filterNot { it.id == id }))
    }

    fun switchTo(context: Context, id: String): Result {
        val state = state(context) ?: return Result.Failure(FailureReason.REGISTRY)
        if (state.activeProfileId == id) return Result.Success
        if (state.profiles.none { it.id == id }) return Result.Failure(FailureReason.NOT_FOUND)
        return try {
            // Marker first, registry last: a crash before the registry write keeps the old
            // profile active; a crash after it means the switch already completed.
            File(context.filesDir, ProfileBootstrap.SWITCHING_MARKER).writeText(id)
            ProfileRegistry(context.filesDir).write(state.copy(activeProfileId = id))
            restart(context)
            Result.Success
        } catch (e: Exception) {
            Result.Failure(FailureReason.REGISTRY)
        }
    }

    private fun write(context: Context, state: ProfileRegistryState): Result = try {
        ProfileRegistry(context.filesDir).write(state)
        Result.Success
    } catch (e: Exception) {
        Result.Failure(FailureReason.REGISTRY)
    }

    private fun deleteProfileFiles(context: Context, profile: Profile) {
        val paths = ProfilePaths.forProfile(context, profile)
        paths.filesRoot.deleteRecursively()
        paths.cacheRoot.deleteRecursively()
        listOf(paths.databaseName(encrypted = false), paths.databaseName(encrypted = true)).forEach { name ->
            val db = context.getDatabasePath(name)
            db.delete()
            File(db.path + "-shm").delete()
            File(db.path + "-wal").delete()
        }
        paths.preferencesName?.let { File(context.dataDir, "shared_prefs/$it.xml").delete() }
    }

    private fun restart(context: Context) {
        // Best effort: WorkManager is shared between profiles, so stop it and clear the tray
        // before the new profile starts. A worker already running may still finish.
        runCatching { WorkManager.getInstance(context).cancelAllWork() }
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancelAll()
        }
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (intent != null) context.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }
}
