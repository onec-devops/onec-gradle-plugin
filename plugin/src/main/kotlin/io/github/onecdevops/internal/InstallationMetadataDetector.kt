package io.github.onecdevops.internal

import io.github.onecdevops.InstallationMetadata

/**
 * Detects [InstallationMetadata] at a candidate [InstallationLocation].
 */
internal interface InstallationMetadataDetector {

    /**
     * Returns the detected [InstallationMetadata] at [location], or `null` if no valid installation is found.
     */
    fun getMetadata(location: InstallationLocation): InstallationMetadata?
}
