package io.github.onecdevops

import org.gradle.api.Task
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested

/** Declares a task's requirement for a 1C:Enterprise platform installation. */
interface UsesPlatform : Task {

    @get:Internal
    val platformVersion: Property<String>

    @get:Nested
    val platform: Property<PlatformInstallationMetadata>
}
