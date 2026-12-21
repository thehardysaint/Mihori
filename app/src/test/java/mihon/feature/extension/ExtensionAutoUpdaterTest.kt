package mihon.feature.extension

import eu.kanade.tachiyomi.extension.model.InstallStep
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class ExtensionAutoUpdaterTest {

    private val updater = ExtensionAutoUpdater(maxAttempts = 3, retryDelayMs = { 0L })

    @Test
    fun `stops after the first successful install`() = runTest {
        var calls = 0
        val failed = updater.update(listOf("ext.a")) {
            calls++
            flowOf(InstallStep.Downloading, InstallStep.Installed)
        }

        calls shouldBe 1
        failed shouldBe emptyList()
    }

    @Test
    fun `retries a failed install and reports it after the last attempt`() = runTest {
        var calls = 0
        val failed = updater.update(listOf("ext.a")) {
            calls++
            flowOf(InstallStep.Downloading, InstallStep.Error)
        }

        calls shouldBe 3
        failed shouldBe listOf("ext.a")
    }

    @Test
    fun `succeeds on a later attempt`() = runTest {
        var calls = 0
        val failed = updater.update(listOf("ext.a")) {
            calls++
            flowOf(if (calls < 3) InstallStep.Error else InstallStep.Installed)
        }

        calls shouldBe 3
        failed shouldBe emptyList()
    }

    @Test
    fun `a flow that never installs counts as a failure`() = runTest {
        val failed = updater.update(listOf("ext.a")) { flowOf(InstallStep.Pending) }

        failed shouldBe listOf("ext.a")
    }

    @Test
    fun `keeps updating the remaining extensions after one fails`() = runTest {
        val seen = mutableListOf<String>()
        val failed = updater.update(listOf("ext.a", "ext.b")) { target ->
            seen += target
            flowOf(if (target == "ext.a") InstallStep.Error else InstallStep.Installed)
        }

        seen.distinct() shouldBe listOf("ext.a", "ext.b")
        failed shouldBe listOf("ext.a")
    }
}
