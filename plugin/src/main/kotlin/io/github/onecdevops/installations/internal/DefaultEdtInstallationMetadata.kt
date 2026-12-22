package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.EdtInstallationMetadata
import io.github.onecdevops.internal.os.executableName
import org.gradle.api.file.Directory
import org.gradle.api.file.RegularFile

internal class DefaultEdtInstallationMetadata(
    override val version: String,
    override val location: Directory,
) : EdtInstallationMetadata {

    override val name: String = "1C:EDT"

    override val edtcli: RegularFile
        get() = location.file(executableName("1cedtcli"))

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DefaultEdtInstallationMetadata) return false
        return version == other.version && location == other.location
    }

    override fun hashCode(): Int = 31 * version.hashCode() + location.hashCode()

    override fun toString(): String = displayName
}
