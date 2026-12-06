package io.github.onecdevops.internal

import io.github.onecdevops.InstallationMetadata

/** Identifies a tool installation at a candidate location. */
internal interface InstallationMetadataDetector {

    fun getMetadata(location: InstallationLocation): InstallationMetadata?
}
