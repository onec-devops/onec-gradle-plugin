package io.github.onecdevops

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class InstallationsFunctionalTest : FunctionalTest() {

    private val platformDir by lazy { projectDir.resolve("platform") }

    @Test
    fun `reports installations without a version request`() {
        buildFile.writeText("plugins { id('io.github.onec-devops.onec') }")

        val result = runner("onecInstallations").build()

        assertNotNull(platformInstallation(result.output))
        assertNotNull(edtInstallation(result.output))
    }

    @Test
    fun `reports no installations when all sources are disabled`() {
        val args = arrayOf(
            "onecInstallations",
            "-Ponec.platform.installations.auto-detect=false",
            "-Ponec.platform.installations.fromEnv=",
            "-Ponec.platform.installations.paths=",
            "-Ponec.edt.installations.auto-detect=false",
            "-Ponec.edt.installations.fromEnv=",
            "-Ponec.edt.installations.paths=",
        )

        val result = runner(*args).build()

        assertContains(result.output, Regex("""\+ 1C:Enterprise\R +\| No installations found"""))
        assertContains(result.output, Regex("""\+ 1C:EDT\R +\| No installations found"""))
    }

    @Test
    fun `reuses the configuration cache for onecInstallations`() {
        val home = platformDir.resolve("8.3.25.1234")
        createPlatformFixture(home)
        val args = arrayOf(
            "onecInstallations",
            "--configuration-cache",
            "-Ponec.platform.installations.auto-detect=false",
            "-Ponec.platform.installations.fromEnv=",
            "-Ponec.platform.installations.paths=${platformDir.path}",
        )
        runner(*args).build()

        val result = runner(*args).build()

        assertContains(result.output, "Reusing configuration cache.")
        assertContains(result.output, "1C:Enterprise (8.3.25.1234)")
        assertContains(result.output, home.path)
    }

    @ParameterizedTest
    @ValueSource(strings = ["onecCreateInfobase", "onecInstallations"])
    fun `discovers installations once across subprojects`(task: String) {
        val version = "8.3.27.2490"
        createPlatformFixture(platformDir.resolve(version))
        val missing = projectDir.resolve("missing")
        buildFile.delete()
        settingsFile.appendText("\ninclude('first', 'second')")
        for (subproject in listOf("first", "second")) {
            projectDir.resolve(subproject).mkdirs()
            projectDir.resolve("$subproject/build.gradle").writeText(
                $$"""
                plugins {
                    id('io.github.onec-devops.onec')
                }

                onec {
                    platformVersion = '8.3.27'
                }

                tasks.named('onecCreateInfobase') {
                    actions.clear()
                    doLast { t -> println("${path}: " + t.platform.get().version) }
                }
                """.trimIndent()
            )
        }

        val result = runner(
            task,
            "-Dorg.gradle.unsafe.isolated-projects=true",
            "-Ponec.platform.installations.auto-detect=false",
            "-Ponec.platform.installations.fromEnv=",
            "-Ponec.platform.installations.paths=${platformDir.path},${missing.path}",
            "-Ponec.edt.installations.auto-detect=false",
            "-Ponec.edt.installations.fromEnv=",
            "-Ponec.edt.installations.paths=",
        ).build()

        if (task == "onecCreateInfobase") {
            assertContains(result.output, ":first:onecCreateInfobase: $version")
            assertContains(result.output, ":second:onecCreateInfobase: $version")
        } else {
            assertEquals(2, Regex(Regex.escape("1C:Enterprise ($version)")).findAll(result.output).count())
        }
        val warning = "No valid installation found (${missing.canonicalPath}: Gradle properties)"
        assertEquals(1, Regex(Regex.escape(warning)).findAll(result.output).count())
    }

    @Test
    fun `reuses the configuration cache when an unrelated environment variable changes`() {
        val args = configurationCacheEnvArgs()
        val environment = populateConfigurationCache(args)
        val changedEnvironment = environment + ("UNRELATED_ONEC_TEST_VAR" to "after")

        val result = runner(*args).withEnvironment(changedEnvironment).build()

        assertContains(result.output, "Reusing configuration cache.")
    }

    @Test
    fun `invalidates the configuration cache when a configured environment variable changes`() {
        val args = configurationCacheEnvArgs()
        val environment = populateConfigurationCache(args)
        val missingPlatform = projectDir.resolve("platform")
        val changedEnvironment = environment + ("PLATFORM_DIR" to missingPlatform.path)

        val result = runner(*args).withEnvironment(changedEnvironment).buildAndFail()

        assertContains(result.output, "environment variable 'PLATFORM_DIR' has changed")
        assertContains(
            result.output,
            "No installation matching 1C:Enterprise platform version $PLATFORM_VERSION found",
        )
    }

    private fun configurationCacheEnvArgs(): Array<String> = arrayOf(
        "onecCreateInfobase",
        "--configuration-cache",
        "-Ponec.platform.installations.auto-detect=false",
        "-Ponec.platform.installations.fromEnv=PLATFORM_DIR",
    )

    private fun populateConfigurationCache(args: Array<String>): Map<String, String> {
        val environment = System.getenv() + mapOf(
            "PLATFORM_DIR" to selectedPlatformHome(),
            "UNRELATED_ONEC_TEST_VAR" to "before",
        )
        runner(*args).withEnvironment(environment).build()
        return environment
    }
}
