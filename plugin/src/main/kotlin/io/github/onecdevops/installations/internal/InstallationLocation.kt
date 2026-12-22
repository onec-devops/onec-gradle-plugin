package io.github.onecdevops.installations.internal

import org.gradle.api.Describable
import java.io.File

/**
 * A candidate installation directory along with its discovery source.
 */
internal class InstallationLocation private constructor(
    val location: File,
    val source: String,
    val isAutoDetected: Boolean,
) : Describable {

    override fun getDisplayName(): String = buildString {
        append("${location.absolutePath}: $source")
        if (isAutoDetected) {
            append(" (auto-detected)")
        }
    }

    fun withLocation(location: File): InstallationLocation =
        InstallationLocation(location, source, isAutoDetected)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is InstallationLocation) return false
        return location == other.location &&
            source == other.source &&
            isAutoDetected == other.isAutoDetected
    }

    override fun hashCode(): Int {
        var result = location.hashCode()
        result = 31 * result + source.hashCode()
        result = 31 * result + isAutoDetected.hashCode()
        return result
    }

    override fun toString(): String = displayName

    companion object {
        fun userDefined(location: File, source: String) =
            InstallationLocation(location, source, isAutoDetected = false)

        fun autoDetected(location: File, source: String) =
            InstallationLocation(location, source, isAutoDetected = true)
    }
}
