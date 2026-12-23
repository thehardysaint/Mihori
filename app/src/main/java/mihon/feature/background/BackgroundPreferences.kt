package mihon.feature.background

import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.PreferenceStore
import tachiyomi.core.common.preference.getEnum

enum class BackgroundType { NONE, COLOR, GRADIENT, IMAGE, GIF }

enum class BackgroundFit { FILL, FIT, CROP, CENTER }

enum class BackgroundScope { ALL, TABS }

/**
 * Everything about the custom app background. Scoped through a single class so it can later be
 * stored per profile without touching call sites.
 */
class BackgroundPreferences(preferenceStore: PreferenceStore) {

    val type: Preference<BackgroundType> = preferenceStore.getEnum("pref_bg_type", BackgroundType.NONE)

    val color: Preference<Int> = preferenceStore.getInt("pref_bg_color", 0xFF0F0F10.toInt())

    val gradientStart: Preference<Int> = preferenceStore.getInt("pref_bg_gradient_start", 0xFF0F0F10.toInt())
    val gradientEnd: Preference<Int> = preferenceStore.getInt("pref_bg_gradient_end", 0xFF1B1B3A.toInt())
    val gradientAngle: Preference<Int> = preferenceStore.getInt("pref_bg_gradient_angle", 135)

    /** Absolute path of the imported image/GIF inside app storage. */
    val imagePath: Preference<String> = preferenceStore.getString("pref_bg_image_path", "")

    val blur: Preference<Int> = preferenceStore.getInt("pref_bg_blur", 0)
    val dim: Preference<Int> = preferenceStore.getInt("pref_bg_dim", 20)
    val brightness: Preference<Int> = preferenceStore.getInt("pref_bg_brightness", 100)
    val saturation: Preference<Int> = preferenceStore.getInt("pref_bg_saturation", 100)
    val opacity: Preference<Int> = preferenceStore.getInt("pref_bg_opacity", 100)

    val fit: Preference<BackgroundFit> = preferenceStore.getEnum("pref_bg_fit", BackgroundFit.CROP)
    val zoom: Preference<Int> = preferenceStore.getInt("pref_bg_zoom", 100)

    /** Image pan, as a percentage of the screen size (0 = centered). */
    val positionX: Preference<Int> = preferenceStore.getInt("pref_bg_position_x", 0)
    val positionY: Preference<Int> = preferenceStore.getInt("pref_bg_position_y", 0)
    val parallax: Preference<Boolean> = preferenceStore.getBoolean("pref_bg_parallax", false)

    val cardOpacity: Preference<Int> = preferenceStore.getInt("pref_bg_card_opacity", 100)
    val topBarOpacity: Preference<Int> = preferenceStore.getInt("pref_bg_top_bar_opacity", 100)
    val bottomBarOpacity: Preference<Int> = preferenceStore.getInt("pref_bg_bottom_bar_opacity", 100)

    /** Automatic scrim so text stays readable on bright images. */
    val readability: Preference<Boolean> = preferenceStore.getBoolean("pref_bg_readability", true)

    val scope: Preference<BackgroundScope> = preferenceStore.getEnum("pref_bg_scope", BackgroundScope.ALL)

    /** Off by default: the reader is the one place a busy background hurts. */
    val showInReader: Preference<Boolean> = preferenceStore.getBoolean("pref_bg_reader", false)

    val animateGif: Preference<Boolean> = preferenceStore.getBoolean("pref_bg_animate", true)
    val gifSpeed: Preference<Int> = preferenceStore.getInt("pref_bg_gif_speed", 100)

    /** Three user slots storing a full snapshot of the settings as a compact string. */
    val presetSlots: List<Preference<String>> = (1..3).map {
        preferenceStore.getString("pref_bg_preset_$it", "")
    }

    fun reset() {
        type.delete()
        color.delete()
        gradientStart.delete()
        gradientEnd.delete()
        gradientAngle.delete()
        imagePath.delete()
        blur.delete()
        dim.delete()
        brightness.delete()
        saturation.delete()
        opacity.delete()
        fit.delete()
        zoom.delete()
        positionX.delete()
        positionY.delete()
        parallax.delete()
        cardOpacity.delete()
        topBarOpacity.delete()
        bottomBarOpacity.delete()
        readability.delete()
        scope.delete()
        showInReader.delete()
        animateGif.delete()
        gifSpeed.delete()
    }
}
