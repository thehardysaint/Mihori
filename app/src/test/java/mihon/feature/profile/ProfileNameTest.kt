package mihon.feature.profile

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ProfileNameTest {

    @Test
    fun `names are trimmed and rejected when empty`() {
        sanitizeProfileName("  Reading  ") shouldBe "Reading"
        sanitizeProfileName("   ").shouldBeNull()
        sanitizeProfileName("").shouldBeNull()
    }

    @Test
    fun `names are clamped to the visible limit without splitting characters`() {
        val long = "a".repeat(40)
        sanitizeProfileName(long) shouldBe "a".repeat(Profile.MAX_NAME_LENGTH)

        val emoji = "😀".repeat(40)
        val clamped = sanitizeProfileName(emoji)!!
        clamped.codePointCount(0, clamped.length) shouldBe Profile.MAX_NAME_LENGTH
    }

    @Test
    fun `names are unique ignoring case and the profile being renamed`() {
        val profiles = listOf(
            Profile(Profile.DEFAULT_ID, "Default", isDefault = true),
            Profile("a", "Manga"),
        )
        isProfileNameAvailable("manga", profiles) shouldBe false
        isProfileNameAvailable("MANGA", profiles, excludingId = "a") shouldBe true
        isProfileNameAvailable("Other", profiles) shouldBe true
    }
}
