package io.github.onecdevops.installations.internal

import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import java.io.File
import java.io.IOException

/**
 * The default implementation of [InstallationRegistry].
 *
 * Collects candidate locations from configured suppliers, canonicalizes paths, probes them with
 * [metadataDetectors], and caches the result lazily.
 */
internal class DefaultInstallationRegistry(
    configuration: InstallationConfiguration,
    suppliers: List<InstallationSupplier>,
    optionalSuppliers: List<InstallationSupplier>,
    private val metadataDetectors: List<InstallationMetadataDetector>,
) : InstallationRegistry {

    private val allSuppliers = if (configuration.isAutoDetectEnabled) {
        suppliers + optionalSuppliers
    } else {
        suppliers
    }

    private val lock = Any()

    // Serializing a Kotlin lazy delegate would start discovery while Gradle writes the configuration cache.
    private var cachedInstallations: List<Installation>? = null

    override val installations: List<Installation>
        get() = synchronized(lock) {
            cachedInstallations ?: discoverInstallations().also { cachedInstallations = it }
        }

    private fun discoverInstallations(): List<Installation> =
        allSuppliers.asSequence()
            .flatMap(InstallationSupplier::get)
            .mapNotNull(::canonicalize)
            .distinctBy { it.location }
            .flatMap(::findInstallationsAt)
            // A parent directory and a direct path may resolve to the same installation root.
            .distinctBy { it.metadata.location.asFile }
            .toList()

    private fun findInstallationsAt(candidate: InstallationLocation): Sequence<Installation> {
        try {
            val directInstallation = readInstallation(candidate)
            if (directInstallation != null) return sequenceOf(directInstallation)
        } catch (e: IOException) {
            reportInvalid(candidate, "Could not resolve the installation path: ${e.message}")
            return emptySequence()
        }

        // Auto-detection suppliers already enumerate candidate directories.
        val installations = if (candidate.isAutoDetected) {
            emptyList()
        } else {
            candidate.location.listFiles(File::isDirectory).orEmpty()
                .sorted()
                .mapNotNull { child -> canonicalize(candidate.withLocation(child)) }
                .mapNotNull { child ->
                    try {
                        readInstallation(child)
                    } catch (e: IOException) {
                        reportInvalid(child, "Could not resolve the installation path: ${e.message}")
                        null
                    }
                }
        }

        if (installations.isEmpty()) reportInvalid(candidate, "No valid installation found")
        return installations.asSequence()
    }

    private fun readInstallation(candidate: InstallationLocation): Installation? {
        val metadata = metadataDetectors.firstNotNullOfOrNull { it.getMetadata(candidate) } ?: return null
        return Installation(candidate.withLocation(metadata.location.asFile), metadata)
    }

    private fun canonicalize(candidate: InstallationLocation): InstallationLocation? = try {
        val location = candidate.location
        // File.canonicalFile does not resolve symbolic links on Windows.
        val resolved = if (location.exists()) location.toPath().toRealPath().toFile() else location.canonicalFile
        candidate.withLocation(resolved)
    } catch (e: IOException) {
        reportInvalid(candidate, "Could not canonicalize the installation path: ${e.message}")
        null
    }

    private fun reportInvalid(candidate: InstallationLocation, reason: String) {
        val message = "$reason (${candidate.displayName})"
        if (candidate.isAutoDetected) logger.info(message) else logger.warn(message)
    }

    private companion object {
        val logger: Logger = Logging.getLogger(DefaultInstallationRegistry::class.java)
    }
}
