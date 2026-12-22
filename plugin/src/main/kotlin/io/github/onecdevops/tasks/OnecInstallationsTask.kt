package io.github.onecdevops.tasks

import io.github.onecdevops.installations.internal.InstallationRegistry
import io.github.onecdevops.installations.internal.OnecInstallationService
import org.gradle.api.DefaultTask
import org.gradle.api.provider.Property
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

/**
 * Represents a task that reports the detected local 1C:Enterprise platform and 1C:EDT installations.
 */
@UntrackedTask(because = "Reports what is installed on the machine")
public abstract class OnecInstallationsTask : DefaultTask() {

    @get:ServiceReference(OnecInstallationService.NAME)
    internal abstract val installationService: Property<OnecInstallationService>

    @TaskAction
    public fun list() {
        val service = installationService.get()
        val platform = report("1C:Enterprise", service.platformRegistry)
        val edt = report("1C:EDT", service.edtRegistry)
        logger.lifecycle("\n$platform\n\n$edt\n")
    }

    private fun report(
        title: String,
        registry: InstallationRegistry,
    ): String {
        val installations = registry.installations

        if (installations.isEmpty()) {
            return """
            | + $title
            |     | No installations found
            """.trimMargin()
        }

        return installations.joinToString("\n\n") { installation ->
            val metadata = installation.metadata
            val path = metadata.location.asFile.absolutePath
            val source = installation.location.source
            """
            | + ${metadata.displayName}
            |     | ${"Location:".padEnd(20)}$path
            |     | ${"Detected by:".padEnd(20)}$source
            """.trimMargin()
        }
    }
}
