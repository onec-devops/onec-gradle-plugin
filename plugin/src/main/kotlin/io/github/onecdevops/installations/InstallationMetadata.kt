package io.github.onecdevops.installations

import org.gradle.api.file.Directory
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal

/**
 * An installed 1C:Enterprise tool distribution.
 *
 * Can be used as a task input:
 * only [version] is tracked as a task input, while [name], [location], and [displayName] are not,
 * so that up-to-date checks and the [build cache](https://docs.gradle.org/current/userguide/build_cache.html)
 * do not depend on machine-specific installation paths.
 */
public sealed interface InstallationMetadata {

    /**
     * The product name of the installed tool, for example `1C:Enterprise` or `1C:EDT`.
     */
    @get:Internal
    public val name: String

    /**
     * The full version of the installed tool.
     */
    @get:Input
    public val version: String

    /**
     * The root directory of the installation.
     */
    @get:Internal
    public val location: Directory

    /**
     * A human-readable label combining [name] and [version], for example `1C:Enterprise (8.3.25.1633)`.
     */
    @get:Internal
    public val displayName: String
        get() = "$name ($version)"
}
