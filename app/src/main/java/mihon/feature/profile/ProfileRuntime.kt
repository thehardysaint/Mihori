package mihon.feature.profile

import android.content.Context
import java.io.File

/**
 * Process-wide access to the active profile. It is resolved once in `App.onCreate` before Injekt
 * registers anything. Call sites that may run in a minimal process (crash handler) use
 * [current] with a Context and fall back to the legacy paths instead of crashing.
 */
object ProfileRuntime {

    @Volatile
    private var paths: ProfilePaths? = null

    fun initialize(context: Context): ProfilePaths {
        val registry = ProfileRegistry(context.filesDir)
        val state = (registry.read() as? ProfileRegistry.LoadResult.Loaded)?.state
        val profile = state?.active() ?: ProfilePaths.legacy(context).profile
        return ProfilePaths.forProfile(context, profile).also { paths = it }
    }

    fun current(context: Context): ProfilePaths = paths ?: ProfilePaths.legacy(context)
}
