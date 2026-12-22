package io.github.onecdevops

import io.github.onecdevops.tasks.OnecBuildTask
import io.github.onecdevops.tasks.OnecInstallationsTask
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.gradle.util.GradleVersion
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class OnecPluginTest {

    @Test
    fun `shares installation discovery across subprojects`() {
        val root = ProjectBuilder.builder().build()
        val first = ProjectBuilder.builder().withName("first").withParent(root).build()
        val second = ProjectBuilder.builder().withName("second").withParent(root).build()

        first.plugins.apply("io.github.onec-devops.onec")
        second.plugins.apply("io.github.onec-devops.onec")

        val firstTask = first.tasks.named("onecInstallations", OnecInstallationsTask::class.java).get()
        val secondTask = second.tasks.named("onecInstallations", OnecInstallationsTask::class.java).get()
        assertSame(firstTask.installationService.get(), secondTask.installationService.get())
    }

    @ParameterizedTest
    @ValueSource(strings = [OnecPlugin.MINIMUM_GRADLE_VERSION, "${OnecPlugin.MINIMUM_GRADLE_VERSION}-rc-1", "9.8.0"])
    fun `accepts Gradle of the minimum version or newer`(version: String) {
        val current = GradleVersion.version(version)

        assertDoesNotThrow { requireSupportedGradle(current) }
    }

    @Test
    fun `rejects Gradle older than the minimum version`() {
        val current = GradleVersion.version("8.14.3")

        val failure = assertFailsWith<GradleException> { requireSupportedGradle(current) }

        assertEquals(
            """
            The onec plugin requires Gradle ${OnecPlugin.MINIMUM_GRADLE_VERSION} or newer, this was 8.14.3.
            Upgrade the Gradle Wrapper: gradlew wrapper --gradle-version ${OnecPlugin.MINIMUM_GRADLE_VERSION}
            """.trimIndent(),
            failure.message
        )
    }

    @Test
    fun `does not overwrite custom properties on OnecBuildTask`() {
        val project = ProjectBuilder.builder().build()
        val customOut = project.layout.buildDirectory.dir("custom-bin")
        val customInfobase = project.layout.buildDirectory.dir("custom-ib")
        val customTask = project.tasks.register("customBuild", OnecBuildTask::class.java) { task ->
            task.outputDirectory.set(customOut)
            task.infobaseDirectory.set(customInfobase)
        }

        project.plugins.apply("io.github.onec-devops.onec")

        assertEquals(customOut.get().asFile, customTask.get().outputDirectory.get().asFile)
        assertEquals(customInfobase.get().asFile, customTask.get().infobaseDirectory.get().asFile)
    }
}
