package mihon.feature.profile

import kotlinx.serialization.Serializable

/**
 * One user profile. The default profile is special: it keeps using the legacy database,
 * preference file, extension folder and caches, so upgrading moves no data.
 */
@Serializable
data class Profile(
    val id: String,
    val name: String,
    val color: Int = 0,
    val createdAt: Long = 0L,
    val isDefault: Boolean = false,
) {
    companion object {
        const val DEFAULT_ID = "default"
        const val MAX_NAME_LENGTH = 32
    }
}

@Serializable
data class ProfileRegistryState(
    val version: Int = CURRENT_VERSION,
    val activeProfileId: String,
    val profiles: List<Profile>,
) {
    fun active(): Profile? = profiles.firstOrNull { it.id == activeProfileId }
        ?: profiles.firstOrNull { it.isDefault }
        ?: profiles.firstOrNull()

    companion object {
        const val CURRENT_VERSION = 1
    }
}

/**
 * Trims a user-entered name and clamps it to the allowed visible length. Returns null when
 * nothing usable is left.
 */
fun sanitizeProfileName(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val codePoints = trimmed.toCodePointArray()
    val clamped = if (codePoints.size <= Profile.MAX_NAME_LENGTH) {
        trimmed
    } else {
        String(codePoints, 0, Profile.MAX_NAME_LENGTH)
    }
    return clamped.trim().takeIf { it.isNotEmpty() }
}

/** Names are unique case-insensitively, ignoring the profile being renamed. */
fun isProfileNameAvailable(
    name: String,
    profiles: List<Profile>,
    excludingId: String? = null,
): Boolean = profiles.none { it.id != excludingId && it.name.equals(name, ignoreCase = true) }

private fun String.toCodePointArray(): IntArray {
    val result = ArrayList<Int>(length)
    var index = 0
    while (index < length) {
        val cp = codePointAt(index)
        result += cp
        index += Character.charCount(cp)
    }
    return result.toIntArray()
}
