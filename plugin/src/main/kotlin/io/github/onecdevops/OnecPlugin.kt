package io.github.onecdevops

import io.github.onecdevops.dsl.OnecExtension
import io.github.onecdevops.installations.internal.OnecInstallationService
import io.github.onecdevops.tasks.*
import org.gradle.api.GradleException
import org.gradle.api.InvalidUserDataException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.api.provider.Provider
import org.gradle.util.GradleVersion

/**
 * The Gradle plugin for 1C:Enterprise projects.
 *
 * Applies Gradle's `base` plugin, registers the `onec` extension ([OnecExtension]), and configures
 * the 1C:Enterprise build tasks.
 */
public class OnecPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        requireSupportedGradle(GradleVersion.current())
        project.pluginManager.apply("base")

        val onec = project.extensions.create("onec", OnecExtension::class.java)
        val installationService = registerInstallationService(project)
        val missingPlatformVersion = project.providers.provider<String> {
            throw missingPlatformVersionException()
        }
        val missingEdtVersion = project.providers.provider<String> {
            throw missingEdtVersionException()
        }

        project.tasks.withType(UsesPlatform::class.java).configureEach { task ->
            task.platformVersion.convention(onec.platformVersion)
            task.platform.convention(
                task.platformVersion.orElse(missingPlatformVersion).flatMap { version ->
                    installationService.flatMap { service -> service.platformFor(version) }
                }
            )
            task.usesService(installationService)
        }

        project.tasks.withType(UsesEdt::class.java).configureEach { task ->
            task.edtVersion.convention(onec.edtVersion)
            task.edt.convention(
                task.edtVersion.orElse(missingEdtVersion).flatMap { version ->
                    installationService.flatMap { service -> service.edtFor(version) }
                }
            )
            task.usesService(installationService)
        }

        project.tasks.register("onecInstallations", OnecInstallationsTask::class.java) { task ->
            task.group = "help"
            task.description = "Displays the detected 1C:Enterprise platform and 1C:EDT installations."
        }

        val buildDirectory = project.layout.buildDirectory
        val binDirectory = buildDirectory.dir("bin")
        val infobase = project.tasks.register("onecCreateInfobase", OnecCreateInfobaseTask::class.java) { task ->
            task.description = "Creates the infobase used as a template by the builds."
            task.infobaseDirectory.convention(buildDirectory.dir("infobases/build"))
        }
        project.tasks.withType(OnecBuildTask::class.java).configureEach { task ->
            task.group = "build"
            task.edtVersion.convention(onec.edtVersion)
            task.infobaseDirectory.convention(infobase.flatMap { it.infobaseDirectory })
            // infobaseDirectory is @Internal, so Gradle does not infer the task dependency from its provider.
            task.dependsOn(infobase)
            task.outputDirectory.convention(binDirectory)
        }

        // A project builds one file; like a jar, it is named after base.archivesName, the project name by default.
        onec.sourceDirectory.convention(project.layout.projectDirectory.dir("src"))
        val archivesName = project.extensions.getByType(BasePluginExtension::class.java).archivesName
        val build = project.tasks.register("onecBuild", OnecBuildTask::class.java) { task ->
            task.description = "Builds the project into a .cf, .cfe, .epf or .erf file."
            task.sourceDirectory.convention(onec.sourceDirectory)
            task.baseName.convention(archivesName)
        }
        project.tasks.named("assemble") { it.dependsOn(build) }
    }

    /**
     * The constants for [OnecPlugin].
     */
    public companion object {
        /**
         * The minimum Gradle version required by this plugin.
         */
        public const val MINIMUM_GRADLE_VERSION: String = "9.1.0"
    }
}

private fun registerInstallationService(project: Project): Provider<OnecInstallationService> =
    project.gradle.sharedServices.registerIfAbsent(
        OnecInstallationService.NAME,
        OnecInstallationService::class.java,
    ) { spec ->
        spec.parameters.platform.configure(project, "platform", "ONEC_HOME")
        spec.parameters.edt.configure(project, "edt", "EDT_HOME")
    }

private fun OnecInstallationService.InstallationParameters.configure(
    project: Project,
    product: String,
    defaultEnvironmentVariable: String,
) {
    val prefix = "onec.$product.installations"

    installationsFromEnvironment.set(
        project.providers.gradleProperty("$prefix.fromEnv")
            .map(::parseList)
            .orElse(listOf(defaultEnvironmentVariable))
    )
    installationsFromPaths.set(
        project.providers.gradleProperty("$prefix.paths")
            .map(::parseList)
            .orElse(emptyList())
    )
    autoDetectEnabled.set(
        project.providers.gradleProperty("$prefix.auto-detect")
            .map(String::toBoolean)
            .orElse(true)
    )
}

private fun parseList(value: String): List<String> =
    value.split(',')
        .map(String::trim)
        .filter(String::isNotEmpty)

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

internal fun requireSupportedGradle(current: GradleVersion) {
    val minVersion = OnecPlugin.MINIMUM_GRADLE_VERSION
    if (current.baseVersion < GradleVersion.version(minVersion)) {
        throw GradleException(
            """
            The onec plugin requires Gradle $minVersion or newer, this was ${current.version}.
            Upgrade the Gradle Wrapper: gradlew wrapper --gradle-version $minVersion
            """.trimIndent()
        )
    }
}
