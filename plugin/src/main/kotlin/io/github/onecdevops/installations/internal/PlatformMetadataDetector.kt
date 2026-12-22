package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.PlatformInstallationMetadata
import org.gradle.api.model.ObjectFactory
import java.io.File
import javax.inject.Inject

/**
 * An [InstallationMetadataDetector] for local 1C:Enterprise platform installations.
 */
internal open class PlatformMetadataDetector @Inject constructor(
    private val objects: ObjectFactory,
) : InstallationMetadataDetector {

    override fun getMetadata(location: InstallationLocation): PlatformInstallationMetadata? {
        val platformLocation = location.location

        if (!platformLocation.isDirectory) return null
        if (!platformLocation.resolve(ibcmdRelativePath()).isFile) return null
        val version = detectVersion(platformLocation) ?: return null

        return DefaultPlatformInstallationMetadata(
            version = version,
            location = objects.directoryProperty().fileValue(platformLocation).get()
        )
    }

    private fun detectVersion(directory: File): String? =
        directory.name.takeIf(VERSION_PATTERN::matches)
            ?: directory.toPath().toRealPath().fileName?.toString()?.takeIf(VERSION_PATTERN::matches)

    private companion object {
        val VERSION_PATTERN = Regex("""8\.\d+\.\d+\.\d+""")
    }
}
