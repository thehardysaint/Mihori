package eu.kanade.domain.extension.interactor

import android.content.pm.PackageInfo
import androidx.core.content.pm.PackageInfoCompat
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.util.system.isDebugBuildType
import mihon.domain.extension.model.MIHORI_SIGNATURE
import mihon.domain.extension.repository.ExtensionStoreRepository
import tachiyomi.core.common.preference.getAndSet

class TrustExtension(
    private val repository: ExtensionStoreRepository,
    private val preferences: SourcePreferences,
) {

    suspend fun isTrusted(pkgInfo: PackageInfo, fingerprints: List<String>): Boolean =
        isTrusted(pkgInfo, fingerprints, trustedFingerprints = null)

    // KMK -->
    /**
     * @param trustedFingerprints signing keys already loaded by the caller, or null to query the
     * stores. Batch loads pass this in so the stores table is read once, not once per extension.
     */
    suspend fun isTrusted(
        pkgInfo: PackageInfo,
        fingerprints: List<String>,
        trustedFingerprints: Set<String>?,
    ): Boolean {
        if (isDebugBuildType) return true
        if (fingerprints.contains(MIHORI_SIGNATURE)) return true
        val trusted = trustedFingerprints ?: runCatching { repository.getAll().map { it.signingKey }.toHashSet() }
            // If the stores DB is unavailable at startup, fall back to individually trusted extensions.
            .getOrDefault(emptySet())
        val key = "${pkgInfo.packageName}:${PackageInfoCompat.getLongVersionCode(pkgInfo)}:${fingerprints.last()}"
        return trusted.any { fingerprints.contains(it) } || key in preferences.trustedExtensions.get()
    }
    // KMK <--

    fun trust(pkgName: String, versionCode: Long, signatureHash: String) {
        preferences.trustedExtensions.getAndSet { exts ->
            // Remove previously trusted versions
            val removed = exts.filterNot { it.startsWith("$pkgName:") }.toMutableSet()

            removed.also { it += "$pkgName:$versionCode:$signatureHash" }
        }
    }

    fun revokeAll() {
        preferences.trustedExtensions.delete()
    }
}
