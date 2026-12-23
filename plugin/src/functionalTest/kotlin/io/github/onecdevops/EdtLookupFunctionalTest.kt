package io.github.onecdevops

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** Exercises 1C:EDT lookup with installation directories that need no runnable CLI. */
class EdtLookupFunctionalTest : FunctionalTest() {

    private val edtDir by lazy { projectDir.resolve("edt") }

    // The files the plugin tells a 1C:EDT project by.
    @BeforeTest
    fun createEdtProject() {
        projectDir.resolve("src/DT-INF").mkdirs()
        projectDir.resolve("src/DT-INF/PROJECT.PMF").writeText("Manifest-Version: 1.0\n")
        projectDir.resolve("src/.project").writeText("<projectDescription><name>sample</name></projectDescription>")
    }

    @Test
    fun `finds the nested 1C EDT installation from the Gradle property`() {
        val home = installEdt(edtDir.resolve("1cedt"))

        val result = runner(
            "onecInstallations",
            "-Ponec.edt.installations.auto-detect=false",
            "-Ponec.edt.installations.fromEnv=",
            "-Ponec.edt.installations.paths=${edtDir.path}",
        ).build()

        assertEquals(home, edtInstallation(result.output)?.home)
        assertEquals("Gradle properties", edtInstallation(result.output)?.source)
    }

    @ParameterizedTest
    @ValueSource(strings = ["EDT_HOME", "EDT_DIR"])
    fun `finds 1C EDT through an environment variable`(variable: String) {
        val home = installEdt(edtDir)
        val arguments = buildList {
            add("onecInstallations")
            add("-Ponec.edt.installations.auto-detect=false")
            if (variable != "EDT_HOME") add("-Ponec.edt.installations.fromEnv=$variable")
        }
        val environment = System.getenv() + (variable to home)

        val result = runner(*arguments.toTypedArray()).withEnvironment(environment).build()

        val installation = edtInstallation(result.output)
        assertEquals(home, installation?.home)
        assertEquals("environment variable '$variable'", installation?.source)
    }

    @Test
    fun `names the requested version when 1C EDT is not found`() {
        requestMissingEdt()

        val result = runner("onecBuild").buildAndFail()

        assertContains(result.output, "No installation matching 1C:EDT version 0.0 found")
    }

    @Test
    fun `asks for the 1C EDT version when it is not set`() {
        val result = runner("onecBuild").buildAndFail()

        assertContains(result.output, "'onec.edtVersion' is not set.")
        assertContains(
            result.output,
            "Set the 1C:EDT version in the onec block, for example: onec { edtVersion = \"2026.2\" }"
        )
    }

    @Test
    fun `asks a UsesEdt task for the 1C EDT version when it is not set`() {
        buildFile.writeText(
            """
            import io.github.onecdevops.tasks.UsesEdt

            plugins {
                id('io.github.onec-devops.onec')
            }

            abstract class CustomEdtTask extends DefaultTask implements UsesEdt {
                @TaskAction
                void run() {
                    println("Selected 1C:EDT: " + edt.get().version)
                }
            }

            tasks.register('customEdt', CustomEdtTask)
            """.trimIndent()
        )

        val result = runner("customEdt", "--configuration-cache").buildAndFail()

        assertContains(result.output, "'onec.edtVersion' is not set.")
        assertContains(
            result.output,
            "Set the 1C:EDT version in the onec block, for example: onec { edtVersion = \"2026.2\" }"
        )
    }

    @Test
    fun `re-runs a UsesEdt task when a newer 1C EDT version is selected`() {
        installEdt(edtDir.resolve("2026.2.1"), "2026.2.1")
        buildFile.writeText(
            """
            import io.github.onecdevops.tasks.UsesEdt

            plugins {
                id('io.github.onec-devops.onec')
            }

            onec {
                edtVersion = '2026.2'
            }

            abstract class CustomEdtTask extends DefaultTask implements UsesEdt {
                @OutputFile
                abstract RegularFileProperty getMarker()

                @TaskAction
                void run() {
                    marker.get().asFile.text = edt.get().version
                }
            }

            tasks.register('customEdt', CustomEdtTask) {
                marker = layout.buildDirectory.file('edt-version.txt')
            }
            """.trimIndent()
        )
        val args = arrayOf(
            "customEdt",
            "-Ponec.edt.installations.auto-detect=false",
            "-Ponec.edt.installations.fromEnv=",
            "-Ponec.edt.installations.paths=${edtDir.path}",
        )
        runner(*args).build()
        assertEquals("2026.2.1", projectDir.resolve("build/edt-version.txt").readText())

        val second = runner(*args).build()
        assertContains(second.output, "> Task :customEdt UP-TO-DATE")

        installEdt(edtDir.resolve("2026.2.2"), "2026.2.2")
        runner(*args).build()
        assertEquals("2026.2.2", projectDir.resolve("build/edt-version.txt").readText())
    }

    @Test
    fun `does not resolve 1C EDT during configuration on dry run`() {
        val result = runner("onecBuild", "--dry-run").build()

        assertContains(result.output, ":onecBuild SKIPPED")
    }

    @Test
    fun `does not resolve 1C EDT for an XML project even when edtVersion is set`() {
        projectDir.resolve("src").deleteRecursively()
        copySources("configuration", "src")
        requestMissingEdt()

        val result = runner("onecBuild", "--configuration-cache").build()

        assertContains(result.output, "Configuration cache entry stored.")
    }

    private fun requestMissingEdt() {
        buildFile.appendText("\nonec.edtVersion = '0.0'")
    }

    private fun installEdt(
        home: File,
        version: String = (EDT_VERSION.split('.') + listOf("0", "0")).take(3).joinToString("."),
    ): String {
        home.resolve("configuration").mkdirs()
        val executable = if (System.getProperty("os.name").startsWith("Windows")) "1cedtcli.exe" else "1cedtcli"
        home.resolve(executable).writeText("")
        home.resolve("configuration/config.ini").writeText("product.version=$version\n")
        return home.canonicalPath
    }
}
