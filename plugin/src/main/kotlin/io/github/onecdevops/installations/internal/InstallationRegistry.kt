package io.github.onecdevops.installations.internal

/**
 * A catalog of discovered local tool installations.
 */
internal interface InstallationRegistry {

    val installations: List<Installation>
}
