package io.github.onecdevops.installations.internal

import io.github.onecdevops.internal.os.OperatingSystem
import java.io.File

/**
 * An [InstallationSupplier] that scans standard 1C:EDT directories.
 */
internal class EdtInstallationSupplier(
    private val configuration: InstallationConfiguration,
    private val os: OperatingSystem = OperatingSystem.current(),
) : InstallationSupplier {

    override val sourceName = "Common 1C:EDT locations"

    override fun get(): Set<InstallationLocation> =
        standardRoots(configuration, os)
            .flatMap { it.listFiles().orEmpty().toList() }
            .filter(File::isDirectory)
            .map { InstallationLocation.autoDetected(it, sourceName) }
            .toSet()

    companion object {
        private fun standardRoots(configuration: InstallationConfiguration, os: OperatingSystem): List<File> =
            when (os) {
                OperatingSystem.WINDOWS -> buildList {
                    listOf("ProgramFiles", "ProgramFiles(x86)")
                        .mapNotNull(configuration::getEnvironmentVariableValue)
                        .forEach { add(File(it, "1C/1CE/components")) }
                    configuration.getEnvironmentVariableValue("LOCALAPPDATA")?.let {
                        add(File(it, "1C/1cedtstart/installations"))
                    }
                }

                OperatingSystem.LINUX -> buildList {
                    add(File("/opt/1C/1CE/components"))
                    configuration.userHome?.let {
                        add(File(it, ".local/share/1C/1cedtstart/installations"))
                    }
                }

                OperatingSystem.OTHER -> emptyList()
            }
    }
}
