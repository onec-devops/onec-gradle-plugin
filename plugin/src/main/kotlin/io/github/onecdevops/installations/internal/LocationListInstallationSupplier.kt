package io.github.onecdevops.installations.internal

import java.io.File

/**
 * An [InstallationSupplier] that reads candidate locations from explicitly configured paths.
 */
internal class LocationListInstallationSupplier(
    private val configuration: InstallationConfiguration,
) : InstallationSupplier {

    override val sourceName: String = "Gradle properties"

    override fun get(): Set<InstallationLocation> =
        configuration.installationsFromPaths
            .map(String::trim)
            .filter(String::isNotEmpty)
            .map {
                InstallationLocation.userDefined(
                    location = File(it),
                    source = sourceName,
                )
            }
            .toSet()
}
