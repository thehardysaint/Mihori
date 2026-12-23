package mihon.feature.profile

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class ProfileRegistryTest {

    @TempDir
    lateinit var tempDir: Path

    private val directory get() = tempDir.toFile()

    private fun state(profiles: List<Profile>, active: String = profiles.first().id) =
        ProfileRegistryState(activeProfileId = active, profiles = profiles)

    @Test
    fun `missing registry is reported as missing`() {
        ProfileRegistry(directory).read() shouldBe ProfileRegistry.LoadResult.Missing
    }

    @Test
    fun `written registry round trips`() {
        val registry = ProfileRegistry(directory)
        val expected = state(
            listOf(
                Profile(Profile.DEFAULT_ID, "Default", isDefault = true, createdAt = 1),
                Profile("a", "Second", createdAt = 2),
            ),
            active = "a",
        )
        registry.write(expected)
        val loaded = registry.read().shouldBeInstanceOf<ProfileRegistry.LoadResult.Loaded>()
        loaded.state shouldBe expected
    }

    @Test
    fun `corrupt registry is reported and can be quarantined`() {
        File(directory, "profiles.json").apply { parentFile.mkdirs() }.writeText("{not json")
        val registry = ProfileRegistry(directory)
        registry.read().shouldBeInstanceOf<ProfileRegistry.LoadResult.Corrupt>()
        val quarantined = registry.quarantine(123)
        quarantined?.isFile shouldBe true
        quarantined?.name shouldBe "profiles.json.corrupt-123"
        registry.read() shouldBe ProfileRegistry.LoadResult.Missing
    }

    @Test
    fun `empty profile list is corrupt`() {
        File(directory, "profiles.json").apply { parentFile.mkdirs() }
            .writeText("""{"activeProfileId":"x","profiles":[]}""")
        ProfileRegistry(directory).read().shouldBeInstanceOf<ProfileRegistry.LoadResult.Corrupt>()
    }

    @Test
    fun `active falls back to the default profile then the first one`() {
        val default = Profile(Profile.DEFAULT_ID, "Default", isDefault = true)
        val other = Profile("a", "Other")
        ProfileRegistryState(activeProfileId = "missing", profiles = listOf(other, default)).active() shouldBe default
        ProfileRegistryState(activeProfileId = "missing", profiles = listOf(other)).active() shouldBe other
        ProfileRegistryState(activeProfileId = "missing", profiles = emptyList()).active() shouldBe null
    }
}
