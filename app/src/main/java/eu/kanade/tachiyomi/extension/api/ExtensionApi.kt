package eu.kanade.tachiyomi.extension.api

import android.content.Context
import eu.kanade.domain.base.BasePreferences
import eu.kanade.domain.extension.interactor.RefreshExtensionStores
import eu.kanade.domain.source.service.SourcePreferences
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.extension.model.Extension
import eu.kanade.tachiyomi.extension.model.findAvailable
import eu.kanade.tachiyomi.extension.model.isOutdatedComparedTo
import exh.source.BlacklistedSources
import exh.source.ExhPreferences
import kotlinx.coroutines.flow.first
import mihon.domain.extension.model.FetchedExtensions
import mihon.domain.extension.repository.ExtensionStoreRepository
import mihon.feature.extension.ExtensionAutoUpdater
import tachiyomi.core.common.util.lang.withIOContext
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import uy.kohesive.injekt.injectLazy

internal class ExtensionApi {

    private val repository: ExtensionStoreRepository by injectLazy()

    // KMK -->
    private val refreshExtensionStores: RefreshExtensionStores by injectLazy()
    private val extensionManager: ExtensionManager by injectLazy()
    private val basePreferences: BasePreferences by injectLazy()
    // KMK <--

    // SY -->
    private val sourcePreferences: SourcePreferences by injectLazy()
    // SY <--

    // KMK -->
    suspend fun findExtensions(): FetchedExtensions {
        // KMK <--
        // KMK -->
        val disabledRepos = sourcePreferences.disabledRepos.get()
        // KMK <--
        return withIOContext {
            repository.fetchExtensions(
                // KMK -->
                disabledRepos,
                // KMK <--
            )
        }
    }

    suspend fun checkForUpdates(context: Context) {
        // KMK -->
        val changedStores = refreshExtensionStores().toMutableList()
        // KMK <--

        val extensions = findExtensions()
            // KMK -->
            .also { changedStores += it.changedStores }
            .extensions
        extensionManager.warnAboutChangedStores(changedStores)
        // KMK <--

        // SY -->
        val blacklistEnabled = sourcePreferences.enableSourceBlacklist.get()
        // SY <--

        // KMK -->
        // Reuse the extensions the manager already loaded instead of parsing every APK and
        // reloading every source class a second time just to look for updates.
        extensionManager.isInitialized.first { it }
        extensionManager.promoteUntrustedExtensions()
        val installedExtensions = extensionManager.installedExtensionsSnapshot
            // KMK <--
            // SY -->
            .filterNot { it.isBlacklisted(blacklistEnabled) }
        // SY <--

        val extensionsWithUpdate = mutableListOf<Extension.Installed>()
        for (installedExt in installedExtensions) {
            // KMK -->
            // Match on package name and signing key: other stores can publish the same package name
            val availableExt = installedExt.findAvailable(extensions) ?: continue
            val hasUpdate = installedExt.isOutdatedComparedTo(availableExt)
            // KMK <--
            if (hasUpdate) {
                extensionsWithUpdate.add(installedExt)
            }
        }

        if (extensionsWithUpdate.isNotEmpty()) {
            // KMK -->
            if (basePreferences.autoUpdateExtensions.get()) {
                autoUpdateExtensions(context, extensionsWithUpdate)
            } else {
                ExtensionUpdateNotifier(context).promptUpdates(extensionsWithUpdate.map { it.name })
            }
            // KMK <--
        }
    }

    // KMK -->
    /**
     * Installs the pending extension updates one by one. Each update is retried a few times so a
     * flaky connection doesn't lose it; anything that still fails gets a notification.
     */
    private suspend fun autoUpdateExtensions(context: Context, extensions: List<Extension.Installed>) {
        val failed = ExtensionAutoUpdater().update(extensions) { extensionManager.updateExtension(it) }
        if (failed.isNotEmpty()) {
            ExtensionUpdateNotifier(context).promptUpdates(failed.map { it.name })
        }
    }
    // KMK <--

    // SY -->
    private fun Extension.isBlacklisted(
        blacklistEnabled: Boolean = sourcePreferences.enableSourceBlacklist.get(),
        // KMK -->
        isHentaiEnabled: Boolean = Injekt.get<ExhPreferences>().isHentaiEnabled.get(),
        // KMK <--
    ): Boolean {
        return pkgName in BlacklistedSources.BLACKLISTED_EXTENSIONS &&
            blacklistEnabled &&
            // KMK -->
            isHentaiEnabled
        // KMK <--
    }
    // SY <--
}
