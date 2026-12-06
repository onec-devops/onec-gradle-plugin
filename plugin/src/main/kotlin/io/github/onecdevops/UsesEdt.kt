package io.github.onecdevops

import org.gradle.api.Task
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Nested

/** Declares a task's requirement for a 1C:EDT installation. */
interface UsesEdt : Task {

    @get:Internal
    val edtVersion: Property<String>

    @get:Nested
    val edt: Property<EdtInstallationMetadata>
}
