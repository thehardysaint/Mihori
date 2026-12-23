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
        val result = ProfileInitializer(
            filesDir = context.filesDir,
            databasesDir = context.getDatabasePath("tachiyomi.db").parentFile
                ?: File(context.dataDir, "databases"),
            sharedPrefsDir = File(context.dataDir, "shared_prefs"),
            legacyDatabaseNames = listOf("tachiyomi.db", CbzCrypto.DATABASE_NAME),
            legacyPreferencesFileName = "${context.packageName}_preferences.xml",
        ).initialize()
        lastResult = result
        return result
    }
}
