package io.github.onecdevops.internal

import io.github.onecdevops.InstallationMetadata

/**
 * A discovered local tool installation paired with its origin.
 */
internal data class Installation(
    val location: InstallationLocation,
    val metadata: InstallationMetadata,
)
