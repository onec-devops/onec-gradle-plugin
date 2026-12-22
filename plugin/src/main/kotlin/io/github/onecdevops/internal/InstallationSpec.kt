package io.github.onecdevops.internal

/**
 * A version requirement for a local tool installation.
 */
internal sealed interface InstallationSpec : Describable {

    val version: String
}

internal data class PlatformInstallationSpec(
    override val version: String,
) : InstallationSpec {
    override val displayName: String
        get() = "1C:Enterprise platform version $version"
}

internal data class EdtInstallationSpec(
    override val version: String,
) : InstallationSpec {
    override val displayName: String
        get() = "1C:EDT version $version"
}
