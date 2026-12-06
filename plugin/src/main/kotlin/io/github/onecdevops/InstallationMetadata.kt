package io.github.onecdevops

import org.gradle.api.file.Directory
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal

/** Describes the product, version, and root directory of an installed tool. */
sealed interface InstallationMetadata {

    @get:Internal
    val name: String

    @get:Input
    val version: String

    @get:Internal
    val location: Directory

    @get:Internal
    val displayName: String
        get() = "$name ($version)"
}
