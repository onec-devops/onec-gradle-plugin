package io.github.onecdevops

import io.github.onecdevops.internal.executableName
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile
import org.gradle.api.tasks.Internal

/** Describes the version and location of an installed 1C:EDT distribution. */
class EdtInstallationMetadata internal constructor(
    override val version: String,
    override val location: Directory,
) : InstallationMetadata {

    override val name: String = "1C:EDT"

    @get:Internal
    val cli: RegularFile
        get() = location.file(executableName("1cedtcli"))

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EdtInstallationMetadata) return false
        return version == other.version && location == other.location
    }

    override fun hashCode(): Int = 31 * version.hashCode() + location.hashCode()

    override fun toString(): String = displayName
}
