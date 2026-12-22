package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.InstallationMetadata

/**
 * Detects [InstallationMetadata] at a candidate [InstallationLocation].
 */
internal interface InstallationMetadataDetector {

    /**
     * Returns the detected [InstallationMetadata] at [location], or `null` if no valid installation is found.
     */
    fun getMetadata(location: InstallationLocation): InstallationMetadata?
}
