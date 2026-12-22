package io.github.onecdevops.installations.internal

import io.github.onecdevops.dsl.onecExtension
import io.github.onecdevops.tasks.OnecInstallationsTask
import io.github.onecdevops.tasks.UsesEdt
import io.github.onecdevops.tasks.UsesPlatform
import org.gradle.api.InvalidUserDataException
import org.gradle.api.Project

/**
 * Configures 1C:Enterprise and 1C:EDT installation discovery for this project.
 */
internal fun Project.configureInstallations() {
    val onec = onecExtension
    val installationService = OnecInstallationService.registerIfAbsent(this)
    val missingPlatformVersion = providers.provider<String> {
        throw missingPlatformVersionException()
    }
    val missingEdtVersion = providers.provider<String> {
        throw missingEdtVersionException()
    }

    tasks.withType(UsesPlatform::class.java).configureEach { task ->
        task.platformVersion.convention(onec.platformVersion)
        task.platform.convention(
            task.platformVersion.orElse(missingPlatformVersion).flatMap { version ->
                installationService.flatMap { service -> service.platformFor(version) }
            }
        )
        task.usesService(installationService)
    }

    tasks.withType(UsesEdt::class.java).configureEach { task ->
        task.edtVersion.convention(onec.edtVersion)
        task.edt.convention(
            task.edtVersion.orElse(missingEdtVersion).flatMap { version ->
                installationService.flatMap { service -> service.edtFor(version) }
            }
        )
        task.usesService(installationService)
    }

    tasks.register("onecInstallations", OnecInstallationsTask::class.java) { task ->
        task.group = "help"
        task.description = "Displays the detected 1C:Enterprise platform and 1C:EDT installations."
    }
}

private fun missingPlatformVersionException(): InvalidUserDataException =
    InvalidUserDataException(
        """
        'onec.platformVersion' is not set.
        Set the platform version in the onec block, for example: onec { platformVersion = "8.3.25" }
        """.trimIndent()
    )

internal fun missingEdtVersionException(): InvalidUserDataException =
    InvalidUserDataException(
        """
        'onec.edtVersion' is not set.
        Set the 1C:EDT version in the onec block, for example: onec { edtVersion = "2026.2" }
        """.trimIndent()
    )
