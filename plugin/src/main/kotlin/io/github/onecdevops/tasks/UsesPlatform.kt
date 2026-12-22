package io.github.onecdevops.tasks

import io.github.onecdevops.dsl.OnecExtension
import io.github.onecdevops.installations.PlatformInstallationMetadata
import org.gradle.api.Task
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested

/**
 * Represents a task using a 1C:Enterprise platform installation inside its
 * [TaskAction](https://docs.gradle.org/current/javadoc/org/gradle/api/tasks/TaskAction.html).
 *
 * Use this interface to configure different tasks to use different platform versions via
 * [Gradle's tasks API](https://docs.gradle.org/current/userguide/more_about_tasks.html#sec:configuring_tasks).
 */
public interface UsesPlatform : Task {

    /**
     * The requested 1C:Enterprise platform version or version prefix, for example `8.3.25`.
     *
     * Used to resolve [platform] when [platform] is not configured explicitly.
     *
     * Default: [OnecExtension.platformVersion]
     */
    @get:Internal
    public val platformVersion: Property<String>

    /**
     * The 1C:Enterprise platform installation configured for this task.
     *
     * Resolved from [platformVersion] by default.
     */
    @get:Nested
    public val platform: Property<PlatformInstallationMetadata>
}
