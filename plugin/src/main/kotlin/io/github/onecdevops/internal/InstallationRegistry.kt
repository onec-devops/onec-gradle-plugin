package io.github.onecdevops.internal

/**
 * A catalog of discovered local tool installations.
 */
internal interface InstallationRegistry {

    val installations: List<Installation>
}
