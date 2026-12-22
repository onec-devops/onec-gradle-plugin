package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.EdtInstallationMetadata
import io.github.onecdevops.internal.os.executableName
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import org.gradle.api.model.ObjectFactory
import java.io.File
import java.io.IOException
import java.util.Properties
import javax.inject.Inject

/**
 * An [InstallationMetadataDetector] for local 1C:EDT installations.
 */
internal open class EdtMetadataDetector @Inject constructor(
    private val objects: ObjectFactory,
) : InstallationMetadataDetector {

    override fun getMetadata(location: InstallationLocation): EdtInstallationMetadata? {
        val directory = location.location
        // EDT Start puts the installation one level below its version directory.
        val edtLocation = directory.resolve("1cedt").takeIf(File::isDirectory) ?: directory

        if (!edtLocation.isDirectory) return null
        if (!hasCli(edtLocation)) return null
        val config = findConfig(edtLocation) ?: return null
        val version = detectVersion(config) ?: return null

        return DefaultEdtInstallationMetadata(
            version = version,
            location = objects.directoryProperty().fileValue(edtLocation.toPath().toRealPath().toFile()).get()
        )
    }

    private fun hasCli(edtLocation: File): Boolean =
        edtLocation.resolve(executableName("1cedtcli")).isFile

    private fun detectVersion(config: File): String? = try {
        Properties().apply {
            config.reader().use { load(it) }
        }.getProperty("product.version")
            ?.trim()
            ?.takeIf(VERSION_PATTERN::matches)
    } catch (e: IOException) {
        logger.debug("Failed to read EDT configuration: {}", config, e)
        null
    } catch (e: IllegalArgumentException) {
        logger.debug("Invalid EDT configuration: {}", config, e)
        null
    }

    private fun findConfig(edtLocation: File): File? =
        edtLocation.resolve("configuration/config.ini").takeIf { it.isFile }

    private companion object {
        val logger: Logger = Logging.getLogger(EdtMetadataDetector::class.java)
        val VERSION_PATTERN = Regex("""\d+\.\d+\.\d+""")
    }
}
