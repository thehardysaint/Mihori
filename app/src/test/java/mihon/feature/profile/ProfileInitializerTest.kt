package mihon.feature.profile

import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

class ProfileInitializerTest {

    @TempDir
    lateinit var tempDir: Path

    private val filesDir get() = File(tempDir.toFile(), "files")
    private val databasesDir get() = File(tempDir.toFile(), "databases")
    private val sharedPrefsDir get() = File(tempDir.toFile(), "shared_prefs")
    private val prefsName = "app.mihori.dev_preferences.xml"

    private var now = 1_000L

    private fun initializer() = ProfileInitializer(
        filesDir = filesDir,
        databasesDir = databasesDir,
        sharedPrefsDir = sharedPrefsDir,
        legacyDatabaseNames = listOf("tachiyomi.db", "mihori_cbz.db"),
        legacyPreferencesFileName = prefsName,
        clock = { now++ },
    )

    private fun seedLegacyData(): Pair<File, File> {
        val db = File(databasesDir, "tachiyomi.db").apply {
            parentFile.mkdirs()
            writeText("db")
        }
        val prefs = File(sharedPrefsDir, prefsName).apply {
            parentFile.mkdirs()
            writeText("prefs")
        }
        return db to prefs
    }

    @Test
    fun `first run creates the default profile and backs up legacy data`() {
        val (db, prefs) = seedLegacyData()
        val initializer = initializer()
        val result = initializer.initialize().shouldBeInstanceOf<ProfileInitializer.Result.Created>()

        result.state.activeProfileId shouldBe Profile.DEFAULT_ID
        result.state.profiles.single().isDefault shouldBe true
        result.state.active()?.id shouldBe Profile.DEFAULT_ID

        ProfileRegistry(filesDir).read().shouldBeInstanceOf<ProfileRegistry.LoadResult.Loaded>()

        val backup = initializer.backupLegacyData().shouldNotBeNull()
        backup.listFiles()!!.map { it.name }
            .shouldContainExactlyInAnyOrder(listOf("tachiyomi.db", prefsName))

        // The originals are untouched.
        db.readText() shouldBe "db"
        prefs.readText() shouldBe "prefs"
    }

    @Test
    fun `second run does nothing and makes no second backup`() {
        seedLegacyData()
        initializer().initialize().shouldBeInstanceOf<ProfileInitializer.Result.Created>()
        initializer().backupLegacyData().shouldNotBeNull()
        initializer().initialize().shouldBeInstanceOf<ProfileInitializer.Result.AlreadyInitialized>()

        File(filesDir, "profile_backup").listFiles()!!.size shouldBe 1
    }

    @Test
    fun `no legacy data means no backup directory`() {
        val initializer = initializer()
        initializer.initialize().shouldBeInstanceOf<ProfileInitializer.Result.Created>()
        initializer.backupLegacyData().shouldBeNull()
        File(filesDir, "profiles.json").isFile shouldBe true
    }

    @Test
    fun `a corrupt registry is quarantined and rebuilt without losing data`() {
        val (db, _) = seedLegacyData()
        File(filesDir, "profiles.json").apply { parentFile.mkdirs() }.writeText("{broken")

        val initializer = initializer()
        val result = initializer.initialize().shouldBeInstanceOf<ProfileInitializer.Result.Created>()
        result.state.profiles.single().id shouldBe Profile.DEFAULT_ID
        initializer.backupLegacyData().shouldNotBeNull()
        db.readText() shouldBe "db"
        filesDir.listFiles()!!.count { it.name.startsWith("profiles.json.corrupt-") } shouldBe 1
    }
}
