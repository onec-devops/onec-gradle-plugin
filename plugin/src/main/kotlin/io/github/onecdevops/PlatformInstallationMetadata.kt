package io.github.onecdevops

import io.github.onecdevops.internal.isWindows
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.tasks.Internal

/** Describes the version and location of an installed 1C:Enterprise platform. */
class PlatformInstallationMetadata internal constructor(
    override val version: String,
    override val location: Directory,
) : InstallationMetadata {

    override val name: String = "1C:Enterprise"

    @get:Internal
    val ibcmd: RegularFile
        get() = location.file(ibcmdRelativePath())

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PlatformInstallationMetadata) return false
        return version == other.version && location == other.location
    }

    override fun hashCode(): Int = 31 * version.hashCode() + location.hashCode()

    override fun toString(): String = displayName
}

internal fun ibcmdRelativePath(): String =
    if (isWindows()) "bin/ibcmd.exe" else "ibcmd"
