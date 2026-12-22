package io.github.onecdevops.installations

import org.gradle.api.file.RegularFile
import org.gradle.api.tasks.Internal

/**
 * An installed 1C:Enterprise platform distribution.
 */
public interface PlatformInstallationMetadata : InstallationMetadata {

    /**
     * The `ibcmd` executable inside the installation.
     */
    @get:Internal
    public val ibcmd: RegularFile
}
