package io.github.onecdevops

import io.github.onecdevops.dsl.OnecExtension
import io.github.onecdevops.installations.internal.configureInstallations
import io.github.onecdevops.internal.build.configureBuild
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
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

        project.extensions.create("onec", OnecExtension::class.java)
        project.configureInstallations()
        project.configureBuild()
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
