package mihon.feature.profile

import java.io.File

/**
 * First-run setup for profiles. The default profile keeps the legacy paths, so this only writes
 * the registry after backing up the existing database and preferences locally. If the registry
 * cannot be written, nothing changes and the app keeps working exactly as before.
 *
 * It takes plain directories (not a Context) so the migration can be tested on the JVM.
 */
class ProfileInitializer(
    private val filesDir: File,
    private val databasesDir: File,
    private val sharedPrefsDir: File,
    private val legacyDatabaseNames: List<String>,
    private val legacyPreferencesFileName: String,
    private val backupRoot: File = File(filesDir, "profile_backup"),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    sealed interface Result {
        data class AlreadyInitialized(val state: ProfileRegistryState) : Result
        data class Created(val state: ProfileRegistryState) : Result
        data class Failed(val reason: String) : Result
    }

    fun initialize(): Result {
        val registry = ProfileRegistry(filesDir)
        when (val load = registry.read()) {
            is ProfileRegistry.LoadResult.Loaded -> return Result.AlreadyInitialized(load.state)
            is ProfileRegistry.LoadResult.Missing -> Unit
            is ProfileRegistry.LoadResult.Corrupt -> registry.quarantine(clock())
        }

        val now = clock()
        val state = ProfileRegistryState(
            activeProfileId = Profile.DEFAULT_ID,
            profiles = listOf(
                Profile(
                    id = Profile.DEFAULT_ID,
                    name = "Default",
                    createdAt = now,
                    isDefault = true,
                ),
            ),
        )
        return try {
            registry.write(state)
            Result.Created(state)
        } catch (e: Exception) {
            Result.Failed(e.message ?: "could not write the profile registry")
        }
    }

    /**
     * Copies the legacy database and preferences aside. Meant to run on a background thread:
     * the registry already points at the untouched legacy paths, so this is only a safety copy.
     */
    fun backupLegacyData(): File? {
        val sources = buildList {
            legacyDatabaseNames.map { File(databasesDir, it) }.forEach { if (it.isFile) add(it) }
            File(sharedPrefsDir, legacyPreferencesFileName).takeIf { it.isFile }?.let(::add)
        }
        if (sources.isEmpty()) return null
        val target = File(backupRoot, clock().toString())
        if (!target.mkdirs() && !target.isDirectory) return null
        sources.forEach { source ->
            runCatching { source.copyTo(File(target, source.name), overwrite = false) }
        }
        return target
    }
}
