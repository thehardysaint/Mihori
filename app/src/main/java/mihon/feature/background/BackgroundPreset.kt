package mihon.feature.background

/**
 * A full snapshot of the app background settings, used by the preset slots. Encoded as a single
 * delimited string; the image path is last so it may contain the delimiter.
 */
data class BackgroundPreset(
    val type: BackgroundType,
    val color: Int,
    val gradientStart: Int,
    val gradientEnd: Int,
    val gradientAngle: Int,
    val imagePath: String,
    val blur: Int,
    val dim: Int,
    val brightness: Int,
    val saturation: Int,
    val opacity: Int,
    val fit: BackgroundFit,
    val zoom: Int,
    val positionX: Int,
    val positionY: Int,
    val parallax: Boolean,
    val cardOpacity: Int,
    val topBarOpacity: Int,
    val bottomBarOpacity: Int,
    val readability: Boolean,
    val scope: BackgroundScope,
    val showInReader: Boolean,
    val animateGif: Boolean,
    val gifSpeed: Int,
) {
    fun encode(): String = listOf(
        type.name,
        color,
        gradientStart,
        gradientEnd,
        gradientAngle,
        blur,
        dim,
        brightness,
        saturation,
        opacity,
        fit.name,
        zoom,
        positionX,
        positionY,
        parallax,
        cardOpacity,
        topBarOpacity,
        bottomBarOpacity,
        readability,
        scope.name,
        showInReader,
        animateGif,
        gifSpeed,
        imagePath.replace("\n", ""),
    ).joinToString(SEPARATOR)

    companion object {
        private const val SEPARATOR = "|"

        fun decode(raw: String): BackgroundPreset? {
            if (raw.isBlank()) return null
            val parts = raw.split(SEPARATOR, limit = 24)
            if (parts.size < 24) return null
            return runCatching {
                BackgroundPreset(
                    type = BackgroundType.valueOf(parts[0]),
                    color = parts[1].toInt(),
                    gradientStart = parts[2].toInt(),
                    gradientEnd = parts[3].toInt(),
                    gradientAngle = parts[4].toInt(),
                    blur = parts[5].toInt(),
                    dim = parts[6].toInt(),
                    brightness = parts[7].toInt(),
                    saturation = parts[8].toInt(),
                    opacity = parts[9].toInt(),
                    fit = BackgroundFit.valueOf(parts[10]),
                    zoom = parts[11].toInt(),
                    positionX = parts[12].toInt(),
                    positionY = parts[13].toInt(),
                    parallax = parts[14].toBooleanStrict(),
                    cardOpacity = parts[15].toInt(),
                    topBarOpacity = parts[16].toInt(),
                    bottomBarOpacity = parts[17].toInt(),
                    readability = parts[18].toBooleanStrict(),
                    scope = BackgroundScope.valueOf(parts[19]),
                    showInReader = parts[20].toBooleanStrict(),
                    animateGif = parts[21].toBooleanStrict(),
                    gifSpeed = parts[22].toInt(),
                    imagePath = parts[23],
                )
            }.getOrNull()
        }
    }
}

fun BackgroundPreferences.snapshot(): BackgroundPreset = BackgroundPreset(
    type = type.get(),
    color = color.get(),
    gradientStart = gradientStart.get(),
    gradientEnd = gradientEnd.get(),
    gradientAngle = gradientAngle.get(),
    imagePath = imagePath.get(),
    blur = blur.get(),
    dim = dim.get(),
    brightness = brightness.get(),
    saturation = saturation.get(),
    opacity = opacity.get(),
    fit = fit.get(),
    zoom = zoom.get(),
    positionX = positionX.get(),
    positionY = positionY.get(),
    parallax = parallax.get(),
    cardOpacity = cardOpacity.get(),
    topBarOpacity = topBarOpacity.get(),
    bottomBarOpacity = bottomBarOpacity.get(),
    readability = readability.get(),
    scope = scope.get(),
    showInReader = showInReader.get(),
    animateGif = animateGif.get(),
    gifSpeed = gifSpeed.get(),
)

fun BackgroundPreferences.restore(preset: BackgroundPreset) {
    type.set(preset.type)
    color.set(preset.color)
    gradientStart.set(preset.gradientStart)
    gradientEnd.set(preset.gradientEnd)
    gradientAngle.set(preset.gradientAngle)
    imagePath.set(preset.imagePath)
    blur.set(preset.blur)
    dim.set(preset.dim)
    brightness.set(preset.brightness)
    saturation.set(preset.saturation)
    opacity.set(preset.opacity)
    fit.set(preset.fit)
    zoom.set(preset.zoom)
    positionX.set(preset.positionX)
    positionY.set(preset.positionY)
    parallax.set(preset.parallax)
    cardOpacity.set(preset.cardOpacity)
    topBarOpacity.set(preset.topBarOpacity)
    bottomBarOpacity.set(preset.bottomBarOpacity)
    readability.set(preset.readability)
    scope.set(preset.scope)
    showInReader.set(preset.showInReader)
    animateGif.set(preset.animateGif)
    gifSpeed.set(preset.gifSpeed)
}
