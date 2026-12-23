package mihon.feature.profile

import android.content.Context
import mihon.core.archive.CbzCrypto
import java.io.File

/** Android entry point for the profile foundation. Called once in `App.onCreate`. */
object ProfileBootstrap {

    @Volatile
    var lastResult: ProfileInitializer.Result? = null
        private set

    fun initialize(context: Context): ProfileInitializer.Result {
        val initializer = ProfileInitializer(
            filesDir = context.filesDir,
            databasesDir = context.getDatabasePath("tachiyomi.db").parentFile
                ?: File(context.dataDir, "databases"),
            sharedPrefsDir = File(context.dataDir, "shared_prefs"),
            legacyDatabaseNames = listOf("tachiyomi.db", CbzCrypto.DATABASE_NAME),
            legacyPreferencesFileName = "${context.packageName}_preferences.xml",
        )
        val result = initializer.initialize()
        if (result is ProfileInitializer.Result.Created) {
            // Never copy a large database on the main thread; the registry already points at the
            // untouched legacy paths, so this safety copy can finish in the background.
            Thread(
                { runCatching { initializer.backupLegacyData() } },
                "profile-backup",
            ).start()
        }
        // A marker means the previous switch was interrupted; the registry already points at the
        // new profile (written last), so the switch is complete and only the marker needs clearing.
        File(context.filesDir, SWITCHING_MARKER).takeIf { it.isFile }?.delete()
        ProfileRuntime.initialize(context)
        lastResult = result
        return result
    }

    const val SWITCHING_MARKER = "profiles.switching"
}
