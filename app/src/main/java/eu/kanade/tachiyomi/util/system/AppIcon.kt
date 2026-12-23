package eu.kanade.tachiyomi.util.system

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import eu.kanade.tachiyomi.R

enum class AppIcon(val alias: String, val iconRes: Int) {
    CLASSIC_RINGED("eu.kanade.tachiyomi.IconClassicRinged", R.mipmap.ic_mihori_classic_ringed),
    CLASSIC_RINGLESS("eu.kanade.tachiyomi.IconClassicRingless", R.mipmap.ic_mihori_classic_ringless),
    MIDNIGHT_RINGED("eu.kanade.tachiyomi.IconMidnightRinged", R.mipmap.ic_mihori_midnight_ringed),
    MIDNIGHT_RINGLESS("eu.kanade.tachiyomi.IconMidnightRingless", R.mipmap.ic_mihori_midnight_ringless),
    CRIMSON_RINGED("eu.kanade.tachiyomi.IconCrimsonRinged", R.mipmap.ic_mihori_crimson_ringed),
    CRIMSON_RINGLESS("eu.kanade.tachiyomi.IconCrimsonRingless", R.mipmap.ic_mihori_crimson_ringless),
    SAKURA_RINGED("eu.kanade.tachiyomi.IconSakuraRinged", R.mipmap.ic_mihori_sakura_ringed),
    SAKURA_RINGLESS("eu.kanade.tachiyomi.IconSakuraRingless", R.mipmap.ic_mihori_sakura_ringless),
    SUNSET_RINGED("eu.kanade.tachiyomi.IconSunsetRinged", R.mipmap.ic_mihori_sunset_ringed),
    SUNSET_RINGLESS("eu.kanade.tachiyomi.IconSunsetRingless", R.mipmap.ic_mihori_sunset_ringless),
    GOLD_RINGED("eu.kanade.tachiyomi.IconGoldRinged", R.mipmap.ic_mihori_gold_ringed),
    GOLD_RINGLESS("eu.kanade.tachiyomi.IconGoldRingless", R.mipmap.ic_mihori_gold_ringless),
    MATCHA_RINGED("eu.kanade.tachiyomi.IconMatchaRinged", R.mipmap.ic_mihori_matcha_ringed),
    MATCHA_RINGLESS("eu.kanade.tachiyomi.IconMatchaRingless", R.mipmap.ic_mihori_matcha_ringless),
    FOREST_RINGED("eu.kanade.tachiyomi.IconForestRinged", R.mipmap.ic_mihori_forest_ringed),
    FOREST_RINGLESS("eu.kanade.tachiyomi.IconForestRingless", R.mipmap.ic_mihori_forest_ringless),
    OCEAN_RINGED("eu.kanade.tachiyomi.IconOceanRinged", R.mipmap.ic_mihori_ocean_ringed),
    OCEAN_RINGLESS("eu.kanade.tachiyomi.IconOceanRingless", R.mipmap.ic_mihori_ocean_ringless),
    LAVENDER_RINGED("eu.kanade.tachiyomi.IconLavenderRinged", R.mipmap.ic_mihori_lavender_ringed),
    LAVENDER_RINGLESS("eu.kanade.tachiyomi.IconLavenderRingless", R.mipmap.ic_mihori_lavender_ringless),
    GRAPE_RINGED("eu.kanade.tachiyomi.IconGrapeRinged", R.mipmap.ic_mihori_grape_ringed),
    GRAPE_RINGLESS("eu.kanade.tachiyomi.IconGrapeRingless", R.mipmap.ic_mihori_grape_ringless),
    SEPIA_RINGED("eu.kanade.tachiyomi.IconSepiaRinged", R.mipmap.ic_mihori_sepia_ringed),
    SEPIA_RINGLESS("eu.kanade.tachiyomi.IconSepiaRingless", R.mipmap.ic_mihori_sepia_ringless),
}

fun Context.currentAppIcon(): AppIcon =
    AppIcon.entries.firstOrNull {
        packageManager.getComponentEnabledSetting(ComponentName(packageName, it.alias)) ==
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    } ?: AppIcon.CLASSIC_RINGED

fun Context.setAppIcon(icon: AppIcon) {
    // Enable the new alias first so a launcher entry always exists
    AppIcon.entries.sortedByDescending { it == icon }.forEach {
        packageManager.setComponentEnabledSetting(
            ComponentName(packageName, it.alias),
            if (it == icon) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            },
            PackageManager.DONT_KILL_APP,
        )
    }
}
