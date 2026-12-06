package io.github.onecdevops.internal

import io.github.onecdevops.InstallationMetadata

/** Represents a local tool installation and records its origin. */
internal data class Installation(
    val location: InstallationLocation,
    val metadata: InstallationMetadata,
)
