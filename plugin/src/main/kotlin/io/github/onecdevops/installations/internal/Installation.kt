package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.InstallationMetadata

/**
 * A discovered local tool installation paired with its origin.
 */
internal data class Installation(
    val location: InstallationLocation,
    val metadata: InstallationMetadata,
)
