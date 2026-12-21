package eu.kanade.domain.ui.model

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Launcher icon variants. Each entry maps to an `activity-alias` declared in the manifest;
 * exactly one of them stays enabled at a time.
 */
enum class AppIcon(
    val id: String,
    val aliasClass: String,
) {
    DEFAULT("default", "eu.kanade.tachiyomi.ui.main.MainActivityDefault"),
    DARK("dark", "eu.kanade.tachiyomi.ui.main.MainActivityDark"),
    ;

    companion object {
        fun fromId(id: String?): AppIcon = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object AppIconManager {
    /**
     * Enables the alias for [icon] and disables every other one. The launcher refreshes the icon
     * shortly after; some launchers only pick it up on their next restart.
     */
    fun apply(context: Context, icon: AppIcon) {
        val packageManager = context.packageManager
        AppIcon.entries.forEach { entry ->
            val newState = if (entry == icon) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            packageManager.setComponentEnabledSetting(
                ComponentName(context.packageName, entry.aliasClass),
                newState,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
