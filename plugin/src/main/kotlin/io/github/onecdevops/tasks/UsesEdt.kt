package io.github.onecdevops.tasks

import io.github.onecdevops.dsl.OnecExtension
import io.github.onecdevops.installations.EdtInstallationMetadata
import org.gradle.api.Task
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested

/**
 * Represents a task using a 1C:EDT installation inside its
 * [TaskAction](https://docs.gradle.org/current/javadoc/org/gradle/api/tasks/TaskAction.html).
 *
 * Use this interface to configure different tasks to use different 1C:EDT versions via
 * [Gradle's tasks API](https://docs.gradle.org/current/userguide/more_about_tasks.html#sec:configuring_tasks).
 */
public interface UsesEdt : Task {

    /**
     * The requested 1C:EDT version or version prefix, for example `2026.2`.
     *
     * Used to resolve [edt] when [edt] is not configured explicitly.
     *
     * Default: [OnecExtension.edtVersion]
     */
    @get:Internal
    public val edtVersion: Property<String>

    /**
     * The 1C:EDT installation configured for this task.
     *
     * Resolved from [edtVersion] by default.
     */
    @get:Nested
    public val edt: Property<EdtInstallationMetadata>
}
