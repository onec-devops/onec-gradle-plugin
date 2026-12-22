package io.github.onecdevops.installations.internal

import io.github.onecdevops.internal.os.OperatingSystem
import java.io.File

/**
 * An [InstallationSupplier] that scans standard 1C:Enterprise platform directories.
 */
internal class PlatformInstallationSupplier(
    private val configuration: InstallationConfiguration,
    private val os: OperatingSystem = OperatingSystem.current(),
) : InstallationSupplier {

    override val sourceName = "Common 1C:Enterprise locations"

    override fun get(): Set<InstallationLocation> =
        standardRoots(configuration, os)
            .flatMap { it.listFiles().orEmpty().toList() }
            .filter(File::isDirectory)
            .map { InstallationLocation.autoDetected(it, sourceName) }
            .toSet()

    companion object {
        private fun standardRoots(configuration: InstallationConfiguration, os: OperatingSystem): List<File> =
            when (os) {
                OperatingSystem.WINDOWS -> windowsRoots(configuration)
                OperatingSystem.LINUX -> listOf("arm64", "e2kv4", "i386", "x86_64").map { File("/opt/1cv8", it) }
                OperatingSystem.OTHER -> emptyList()
            }

        private fun windowsRoots(configuration: InstallationConfiguration): List<File> = buildList {
            listOf("ProgramFiles", "ProgramFiles(x86)")
                .mapNotNull(configuration::getEnvironmentVariableValue)
                .forEach { add(File(it, "1cv8")) }

            configuration.getEnvironmentVariableValue("LOCALAPPDATA")?.let {
                add(File(it, "Programs/1cv8"))
                add(File(it, "Programs/1cv8_x86"))
                add(File(it, "Programs/1cv8_x64"))
            }
        }
    }
}
