package io.github.onecdevops.installations

import org.gradle.api.file.RegularFile
import org.gradle.api.tasks.Internal

/**
 * An installed 1C:EDT distribution.
 */
public interface EdtInstallationMetadata : InstallationMetadata {

    /**
     * The `1cedtcli` executable inside the installation.
     */
    @get:Internal
    public val edtcli: RegularFile
}
