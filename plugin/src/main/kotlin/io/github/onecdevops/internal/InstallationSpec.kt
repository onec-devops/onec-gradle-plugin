package io.github.onecdevops.internal

/** Specifies the product and version of a required tool installation. */
internal sealed interface InstallationSpec : Describable {

    val version: String
}

/** A version requirement for the 1C:Enterprise platform. */
internal data class PlatformInstallationSpec(
    override val version: String,
) : InstallationSpec {
    override val displayName: String
        get() = "1C:Enterprise platform version $version"
}

/** A version requirement for 1C:EDT. */
internal data class EdtInstallationSpec(
    override val version: String,
) : InstallationSpec {
    override val displayName: String
        get() = "1C:EDT version $version"
}
