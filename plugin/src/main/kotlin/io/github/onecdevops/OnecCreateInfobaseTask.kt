package io.github.onecdevops

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import java.io.File
import javax.inject.Inject

/**
 * Represents a task that creates an empty file-based 1C:Enterprise infobase.
 */
@DisableCachingByDefault(because = "Not worth caching")
public abstract class OnecCreateInfobaseTask : DefaultTask(), UsesIbcmd {

    @get:Inject
    protected abstract val fileSystemOperations: FileSystemOperations

    /**
     * The destination directory for the created infobase.
     */
    @get:OutputDirectory
    public abstract val infobaseDir: DirectoryProperty

    @TaskAction
    public fun create() {
        val serverDataDir = File(temporaryDir, "standalone-server")

        fileSystemOperations.delete {
            it.delete(infobaseDir, serverDataDir)
        }

        try {
            ibcmd(
                "infobase",
                "create",
                "--data=$serverDataDir",
                "--db-path=${infobaseDir.get().asFile}",
            )
        } finally {
            fileSystemOperations.delete {
                it.delete(serverDataDir)
            }
        }
    }
}
