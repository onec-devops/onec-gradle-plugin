package io.github.onecdevops.tasks

import io.github.onecdevops.dsl.OnecExtension
import io.github.onecdevops.installations.EdtInstallationMetadata
import io.github.onecdevops.installations.internal.OnecInstallationService
import io.github.onecdevops.installations.internal.missingEdtVersionException
import io.github.onecdevops.internal.sources.*
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.InvalidUserDataException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.FileTree
import org.gradle.api.provider.Property
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.*
import java.io.File
import javax.inject.Inject

/**
 * Represents a task that builds a 1C:Enterprise artifact from an XML dump or a 1C:EDT project.
 */
@CacheableTask
public abstract class OnecBuildTask : DefaultTask(), UsesIbcmd {

    @get:Inject
    protected abstract val fileSystemOperations: FileSystemOperations

    /**
     * The directory containing the sources to build.
     */
    @get:Internal
    public abstract val sourceDirectory: DirectoryProperty

    /**
     * The configured task input files from [sourceDirectory] used to produce the build artifact.
     */
    @get:InputFiles
    @get:SkipWhenEmpty
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public val sources: FileTree
        get() = sourceDirectory.asFileTree

    /**
     * The requested 1C:EDT version or version prefix, for example `2026.2`.
     *
     * Used only for 1C:EDT projects when [edt] is not set.
     *
     * Default: [OnecExtension.edtVersion]
     */
    @get:Internal
    public abstract val edtVersion: Property<String>

    /**
     * The 1C:EDT installation configured explicitly for this task.
     *
     * Takes precedence over [edtVersion].
     */
    @get:Internal
    public abstract val edt: Property<EdtInstallationMetadata>

    @get:ServiceReference(OnecInstallationService.NAME)
    internal abstract val installationService: Property<OnecInstallationService>

    // Track only the version as @Input so Gradle evaluates it at execution time
    // instead of during task graph construction.
    @get:Input
    @get:Optional
    internal val resolvedEdtVersion: String?
        get() = resolveEdt()?.version

    /**
     * The directory of the empty file-based template infobase copied for the build.
     *
     * Default: [OnecCreateInfobaseTask.infobaseDirectory]
     */
    // Recreating the empty template changes its files without changing the build result.
    @get:Internal
    public abstract val infobaseDirectory: DirectoryProperty

    /**
     * The destination directory where the built artifact can be found.
     *
     * Default: `build/bin`
     */
    @get:Internal
    public abstract val outputDirectory: DirectoryProperty

    /**
     * The base name (without extension) of the produced artifact file.
     */
    @get:Internal
    public abstract val baseName: Property<String>

    /**
     * The output artifact file produced by this task.
     */
    // Derive the extension here so source contents do not become configuration cache inputs.
    @get:OutputFile
    public val outputFile: File
        get() {
            val extension = DefaultOnecSourcesInspector.inspect(sourceDirectory.get().asFile)
                ?.objectKind?.fileExtension
                ?: OnecSources.ObjectKind.CONFIGURATION.fileExtension
            return outputDirectory.file("${baseName.get()}.$extension").get().asFile
        }

    @TaskAction
    public fun build() {
        val exportDirectory = File(temporaryDir, "xml")
        val serverDataDirectory = File(temporaryDir, "standalone-server")
        val databaseDataDirectory = File(serverDataDirectory, "db-data")
        val sourceDirectory = this.sourceDirectory.get().asFile
        val onecSources = DefaultOnecSourcesInspector.inspect(sourceDirectory)
            ?: throw InvalidUserDataException("No valid 1C sources found in '$sourceDirectory'")
        val output = outputDirectory.file("${baseName.get()}.${onecSources.objectKind.fileExtension}").get().asFile

        fileSystemOperations.delete {
            it.delete(exportDirectory, serverDataDirectory, output)
        }

        try {
            val xmlDirectory = when (onecSources) {
                is XmlSources -> onecSources.location
                is EdtSources -> exportEdtProject(onecSources, exportDirectory)
            }
            val extensionName = onecSources.name.takeIf { onecSources.objectKind == OnecSources.ObjectKind.EXTENSION }

            fileSystemOperations.copy {
                it.from(infobaseDirectory)
                it.into(databaseDataDirectory)
            }

            val infobaseArgs = listOfNotNull(
                "--data=$serverDataDirectory",
                "--db-path=$databaseDataDirectory",
                extensionName?.let { "--extension=$it" },
            )

            when (onecSources.objectKind) {
                OnecSources.ObjectKind.EXTERNAL_DATA_PROCESSOR,
                OnecSources.ObjectKind.EXTERNAL_REPORT,
                    -> {
                    // External processors and reports can be built directly into files
                    // without loading them into the infobase.
                    ibcmd(
                        "infobase", "config", "import",
                        *infobaseArgs.toTypedArray(),
                        "--out=${output.path}",
                        xmlDirectory.path,
                    )
                }

                OnecSources.ObjectKind.CONFIGURATION,
                OnecSources.ObjectKind.EXTENSION,
                    -> {
                    // Separate import and save calls perform better for large configurations.
                    ibcmd(
                        "infobase", "config", "import",
                        *infobaseArgs.toTypedArray(),
                        xmlDirectory.path,
                    )

                    ibcmd(
                        "infobase", "config", "save",
                        *infobaseArgs.toTypedArray(),
                        output.path,
                    )
                }
            }
        } catch (e: GradleException) {
            // ibcmd can leave an empty output file after a failure.
            output.delete()
            throw e
        } finally {
            fileSystemOperations.delete {
                it.delete(exportDirectory, serverDataDirectory)
            }
        }
    }

    // Converts the 1C:EDT project to an XML dump and returns the directory ready for ibcmd import.
    private fun exportEdtProject(sources: EdtSources, targetDirectory: File): File {
        // EDT locks its workspace and remembers imported projects between runs.
        val workspaceDirectory = File(temporaryDir, "workspace")
        val scriptFile = File(temporaryDir, "export.txt")

        fileSystemOperations.delete {
            it.delete(workspaceDirectory, scriptFile)
        }

        // Import explicitly because an implicit import during export can omit BSL modules.
        // Use forward slashes because the CLI interprets backslashes as escapes.
        scriptFile.writeText(
            """
            import --project "${sources.location.invariantSeparatorsPath}"
            export --project-name "${sources.projectName}" --configuration-files "${targetDirectory.invariantSeparatorsPath}"
            """.trimIndent()
        )

        try {
            val output = edtcli(
                checkNotNull(resolveEdt()) { "1C:EDT installation was not resolved for '${sources.location}'" },
                "-data", workspaceDirectory.path,
                "-vmargs", "-Dfile.encoding=UTF-8",
                "-file", scriptFile.path,
            )

            // On Linux the CLI can exit successfully even when a script command fails.
            if (targetDirectory.list().isNullOrEmpty()) {
                throw GradleException("1cedtcli export exported nothing:\n$output")
            }
        } finally {
            fileSystemOperations.delete {
                it.delete(workspaceDirectory, scriptFile)
            }
        }

        // ibcmd expects the kind-specific subdirectory for an external object exported from 1C:EDT.
        return when (sources.objectKind) {
            OnecSources.ObjectKind.EXTERNAL_DATA_PROCESSOR -> File(targetDirectory, "ExternalDataProcessors")
            OnecSources.ObjectKind.EXTERNAL_REPORT -> File(targetDirectory, "ExternalReports")
            else -> targetDirectory
        }
    }

    private fun resolveEdt(): EdtInstallationMetadata? {
        val location = sourceDirectory.orNull?.asFile ?: return null
        if (!EdtSourcesInspector.isEdtProject(location)) return null
        return edt.orNull ?: installationService.get().edtFor(
            edtVersion.orNull ?: throw missingEdtVersionException()
        ).get()
    }
}
