package mihon.feature.profile

import android.content.Context
import eu.kanade.tachiyomi.data.cache.PagePreviewCache
import mihon.core.archive.CbzCrypto
import java.io.File

/**
 * Resolves every per-profile location. The default profile always keeps the legacy paths, so
 * existing installs never move data; new profiles live under `files/profiles/<id>` and
 * `cache/profiles/<id>`.
 */
class ProfilePaths private constructor(
    val profile: Profile,
    private val context: Context,
) {
    val isDefault: Boolean get() = profile.isDefault

    val filesRoot: File = if (isDefault) context.filesDir else File(context.filesDir, "profiles/${profile.id}")
    val cacheRoot: File = if (isDefault) context.cacheDir else File(context.cacheDir, "profiles/${profile.id}")

    /** The default profile keeps the historical name so its existing database is found. */
    fun databaseName(encrypted: Boolean): String = when {
        isDefault -> if (encrypted) CbzCrypto.DATABASE_NAME else LEGACY_DATABASE_NAME
        encrypted -> "profile_${profile.id}_encrypted.db"
        else -> "profile_${profile.id}.db"
    }

    /** Null means the platform default SharedPreferences file (the legacy location). */
    val preferencesName: String? =
        if (isDefault) null else "profile_${profile.id}_preferences"

    val extensionsDir: File
        get() = if (isDefault) File(context.filesDir, "exts") else File(filesRoot, "exts")

    fun coverDir(name: String): File = if (isDefault) {
        context.getExternalFilesDir(name) ?: File(context.filesDir, name).also { it.mkdirs() }
    } else {
        File(filesRoot, name).also { it.mkdirs() }
    }

    val chapterCacheDir: File get() = File(cacheRoot, "chapter_disk_cache")
    val pagePreviewCacheDir: File get() = File(cacheRoot, PagePreviewCache.PARAMETER_CACHE_DIRECTORY)
    val imageCacheDir: File get() = File(cacheRoot, "image_cache")
    val downloadCacheDir: File get() = File(cacheRoot, "dl_index_cache_v3")
    val backgroundDir: File get() = File(filesRoot, "backgrounds")
    val syncTempFile: File get() = File(cacheRoot, "tachiyomi_sync_data.proto.gz")

    companion object {
        const val LEGACY_DATABASE_NAME = "tachiyomi.db"

        fun forProfile(context: Context, profile: Profile): ProfilePaths = ProfilePaths(profile, context)

        fun legacy(context: Context): ProfilePaths = ProfilePaths(
            Profile(
                id = Profile.DEFAULT_ID,
                name = "Default",
                isDefault = true,
            ),
            context,
        )
    }
}
