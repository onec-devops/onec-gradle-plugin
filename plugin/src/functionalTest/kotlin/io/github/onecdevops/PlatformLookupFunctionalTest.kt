package io.github.onecdevops

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class PlatformLookupFunctionalTest : FunctionalTest() {

    private val platformDir by lazy { projectDir.resolve("platform") }

    @Test
    fun `finds the platform under a parent directory from the Gradle property`() {
        val home = File(selectedPlatformHome())

        val result = runner(
            "onecInstallations",
            "-Ponec.platform.installations.auto-detect=false",
            "-Ponec.platform.installations.fromEnv=",
            "-Ponec.platform.installations.paths=${home.parent}",
        ).build()

        assertEquals(home.path, platformInstallation(result.output)?.home)
        assertEquals("Gradle properties", platformInstallation(result.output)?.source)
    }

    @ParameterizedTest
    @ValueSource(strings = ["ONEC_HOME", "PLATFORM_DIR"])
    fun `finds the platform through an environment variable`(variable: String) {
        val home = selectedPlatformHome()
        val arguments = buildList {
            add("onecInstallations")
            add("-Ponec.platform.installations.auto-detect=false")
            if (variable != "ONEC_HOME") add("-Ponec.platform.installations.fromEnv=$variable")
        }
        val environment = System.getenv() + (variable to home)

        val result = runner(*arguments.toTypedArray()).withEnvironment(environment).build()

        val installation = platformInstallation(result.output)
        assertEquals(home, installation?.home)
        assertEquals("environment variable '$variable'", installation?.source)
    }

    @Test
    fun `names the requested version when the platform is not found`() {
        requestMissingPlatform()

        val result = runner("onecBuild").buildAndFail()

        assertContains(result.output, "No installation matching 1C:Enterprise platform version 0.0 found")
    }

    @Test
    fun `selects a newly installed platform after invalidating the configuration cache`() {
        val older = "8.3.27.2342"
        val newer = "8.3.27.2490"
        createPlatformFixture(platformDir.resolve(older))
        buildFile.appendText(
            """

            onec.platformVersion = '8.3.27'
            tasks.named('onecCreateInfobase') {
                actions.clear()
                doLast { task -> println("Selected platform: " + task.platform.get().version) }
            }

            """.trimIndent()
        )
        val args = arrayOf(
            "onecCreateInfobase",
            "--configuration-cache",
            "-Ponec.platform.installations.auto-detect=false",
            "-Ponec.platform.installations.fromEnv=",
            "-Ponec.platform.installations.paths=${platformDir.path}",
        )
        val initial = runner(*args).build()
        assertContains(initial.output, "Selected platform: $older")
        assertContains(initial.output, "Configuration cache entry stored.")
        createPlatformFixture(platformDir.resolve(newer))

        val result = runner(*args).build()

        assertContains(result.output, "because directory 'platform' has changed")
        assertContains(result.output, "Selected platform: $newer")
    }

    @Test
    fun `asks for the platform version when it is not set`() {
        buildFile.writeText("plugins { id('io.github.onec-devops.onec') }")

        val result = runner("onecCreateInfobase", "--configuration-cache").buildAndFail()

        assertContains(result.output, "'onec.platformVersion' is not set.")
        assertContains(result.output, "onec { platformVersion = \"8.3.25\" }")
    }

    private fun requestMissingPlatform() {
        copySources("configuration", "src")
        buildFile.appendText("\nonec.platformVersion = '0.0'")
    }
}
