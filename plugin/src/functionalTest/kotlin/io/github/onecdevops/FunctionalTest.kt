package io.github.onecdevops

import org.gradle.testkit.runner.GradleRunner
import org.gradle.util.GradleVersion
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.BeforeTest

/**
 * A test that runs builds of a project with the plugin applied. The builds call the real ibcmd
 * and fail without an installed platform; a machine that keeps it outside the standard
 * directories points ONEC_HOME to it.
 */
abstract class FunctionalTest {

    @field:TempDir
    lateinit var projectDir: File

    protected val buildFile by lazy { projectDir.resolve("build.gradle") }
    protected val settingsFile by lazy { projectDir.resolve("settings.gradle") }

    @BeforeTest
    fun createProject() {
        settingsFile.writeText("rootProject.name = 'sample'")
        buildFile.writeText(
            """
            plugins {
                id('io.github.onec-devops.onec')
            }

            onec {
                platformVersion = '$PLATFORM_VERSION'
            }
            """.trimIndent()
        )
    }

    protected fun runner(vararg arguments: String): GradleRunner =
        GradleRunner.create()
            .forwardOutput()
            .withPluginClasspath()
            .withArguments(*arguments)
            .withProjectDir(projectDir)
            .apply {
                System.getProperty("testGradleVersion")?.let { withGradleVersion(it) }
            }

    protected fun copySources(resource: String, target: String) {
        sourceFixture(resource).copyRecursively(projectDir.resolve(target))
    }

    protected fun sourceFixture(name: String): File {
        val resource = checkNotNull(javaClass.getResource("/$name")) {
            "Missing test resource: /$name"
        }
        return File(resource.toURI())
    }

    /** Home of the newest platform installation matching the requested version. */
    protected fun selectedPlatformHome(): String {
        val installations = runner("onecInstallations").build().output
        return checkNotNull(platformInstallation(installations)?.home) {
            "onecInstallations did not report a matching platform installation:\n$installations"
        }
    }

    protected fun platformInstallation(output: String): ListedInstallation? =
        matchingInstallation(output, "1C:Enterprise", PLATFORM_VERSION)

    protected fun edtInstallation(output: String): ListedInstallation? =
        matchingInstallation(output, "1C:EDT", EDT_VERSION)

    private fun matchingInstallation(output: String, product: String, requested: String): ListedInstallation? {
        val block = Regex(
            """^ \+ ${Regex.escape(product)} \(([\d.]+)\)\R""" +
                """ +\| Location: +([^\r\n]+)\R +\| Detected by: +([^\r\n]+)$""",
            RegexOption.MULTILINE,
        )
        return block.findAll(output)
            .map { ListedInstallation(it.groupValues[1], it.groupValues[2], it.groupValues[3]) }
            .filter { it.version == requested || it.version.startsWith("$requested.") }
            .maxByOrNull { GradleVersion.version(it.version) }
    }

    /** Loads the configuration [file] into a new infobase and exports it to XML, to see what was built. */
    protected fun exportToXml(file: File): File {
        val home = File(selectedPlatformHome())
        val ibcmd = listOf("bin/ibcmd.exe", "ibcmd").map { home.resolve(it) }.first { it.isFile }
        val work = projectDir.resolve("export")
        val infobase = arrayOf("--data=${work.resolve("data")}", "--db-path=${work.resolve("ib")}")
        for (args in listOf(
            arrayOf("infobase", "create", *infobase),
            arrayOf("infobase", "config", "load", *infobase, file.path),
            arrayOf("infobase", "config", "export", *infobase, work.resolve("xml").path)
        )) {
            val process = ProcessBuilder(ibcmd.path, *args).redirectErrorStream(true).start()
            val output = process.inputStream.readBytes().decodeToString()
            check(process.waitFor() == 0) { "ibcmd ${args.take(3).joinToString(" ")} failed:\n$output" }
        }
        return work.resolve("xml")
    }

    protected fun createPlatformFixture(home: File) {
        val ibcmdPath = if (System.getProperty("os.name").startsWith("Windows", ignoreCase = true)) {
            "bin/ibcmd.exe"
        } else {
            "ibcmd"
        }
        home.resolve(ibcmdPath).apply {
            parentFile.mkdirs()
            writeText("Invalid ibcmd executable")
        }
    }

    companion object {
        /** The platform the tests ask for: `-PtestPlatformVersion`, by default any build of 8.3. */
        val PLATFORM_VERSION: String = System.getProperty("testPlatformVersion") ?: "8.3"

        /** The 1C:EDT the tests that need it ask for: `-PtestEdtVersion`, by default any build of 2026. */
        val EDT_VERSION: String = System.getProperty("testEdtVersion") ?: "2026"
    }

    protected data class ListedInstallation(val version: String, val home: String, val source: String)
}
