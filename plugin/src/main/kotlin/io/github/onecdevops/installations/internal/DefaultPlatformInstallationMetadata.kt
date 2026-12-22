package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.PlatformInstallationMetadata
import io.github.onecdevops.internal.os.isWindows
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile

internal class DefaultPlatformInstallationMetadata(
    override val version: String,
    override val location: Directory,
) : PlatformInstallationMetadata {

    override val name: String = "1C:Enterprise"

    override val ibcmd: RegularFile
        get() = location.file(ibcmdRelativePath())

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DefaultPlatformInstallationMetadata) return false
        return version == other.version && location == other.location
    }

    override fun hashCode(): Int = 31 * version.hashCode() + location.hashCode()

    override fun toString(): String = displayName
}

internal fun ibcmdRelativePath(): String =
    if (isWindows()) "bin/ibcmd.exe" else "ibcmd"
