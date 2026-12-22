package io.github.onecdevops.installations.internal

import org.gradle.api.Describable

/**
 * A version requirement for a local tool installation.
 */
internal sealed interface InstallationSpec : Describable {

    val version: String
}

internal data class PlatformInstallationSpec(
    override val version: String,
) : InstallationSpec {
    override fun getDisplayName(): String = "1C:Enterprise platform version $version"
}

internal data class EdtInstallationSpec(
    override val version: String,
) : InstallationSpec {
    override fun getDisplayName(): String = "1C:EDT version $version"
}
