package io.github.onecdevops.installations.internal

import java.io.File

/**
 * An [InstallationSupplier] that reads candidate locations from configured environment variables.
 */
internal class EnvironmentVariableListInstallationSupplier(
    private val configuration: InstallationConfiguration,
) : InstallationSupplier {

    override val sourceName = "Environment variables"

    override fun get(): Set<InstallationLocation> =
        configuration.installationsFromEnvironment
            .mapNotNull { name ->
                configuration.getEnvironmentVariableValue(name)
                    ?.trim()
                    ?.takeIf(String::isNotEmpty)
                    ?.let { path ->
                        InstallationLocation.userDefined(
                            location = File(path),
                            source = "environment variable '$name'",
                        )
                    }
            }
            .toSet()
}
