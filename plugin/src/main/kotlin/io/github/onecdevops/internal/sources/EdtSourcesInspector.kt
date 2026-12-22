package io.github.onecdevops.internal.sources

import io.github.onecdevops.internal.io.forEachChild
import io.github.onecdevops.internal.io.readRootElement
import org.gradle.api.InvalidUserDataException
import java.io.File
import javax.xml.stream.XMLStreamReader

/**
 * An [OnecSourcesInspector] for 1C:EDT projects.
 */
internal object EdtSourcesInspector : OnecSourcesInspector {

    /**
     * Returns `true` if [location] contains a 1C:EDT project descriptor.
     */
    fun isEdtProject(location: File): Boolean = File(location, "DT-INF/PROJECT.PMF").isFile

    override fun inspect(location: File): EdtSources? {
        if (!isEdtProject(location)) return null

        val project = readProjectDescription(File(location, ".project"))
        val projectName = project.name ?: return null

        val metadataFile = if (project.hasNature("V8ExternalObjectsNature")) {
            findSingleExternalObjectFile(location)
        } else {
            File(location, "src/Configuration/Configuration.mdo").takeIf(File::isFile) ?: return null
        }
        val metadata = readMetadataObject(metadataFile) ?: return null
        val objectKind = if (
            metadata.objectKind == OnecSources.ObjectKind.CONFIGURATION &&
            project.hasNature("V8ExtensionNature")
        ) {
            OnecSources.ObjectKind.EXTENSION
        } else {
            metadata.objectKind
        }

        return EdtSources(
            location = location,
            objectKind = objectKind,
            name = metadata.name,
            projectName = projectName,
        )
    }

    private fun findSingleExternalObjectFile(location: File): File {
        val mdoFiles = File(location, "src")
            .listFiles(File::isDirectory).orEmpty().sorted()
            .flatMap { kindDirectory ->
                kindDirectory.listFiles(File::isDirectory).orEmpty().sorted().mapNotNull { objectDirectory ->
                    objectDirectory.listFiles { file -> file.isFile && file.extension == "mdo" }
                        .orEmpty()
                        .minOrNull()
                }
            }

        return mdoFiles.singleOrNull() ?: throw externalObjectsNotOneException(
            location,
            mdoFiles.map { "${it.parentFile.parentFile.name}/${it.parentFile.name}" },
        )
    }

    private fun readProjectDescription(projectFile: File): ProjectDescription {
        if (!projectFile.isFile) return ProjectDescription(name = null, natures = emptySet())

        var name: String? = null
        val natures = mutableSetOf<String>()

        projectFile.readRootElement {
            forEachChild { tag ->
                when (tag) {
                    "name" -> name = elementText.trim().ifEmpty { null }
                    "natures" -> forEachChild { child ->
                        if (child == "nature") natures += elementText.trim()
                    }
                }
            }
        }

        return ProjectDescription(name, natures)
    }

    private fun readMetadataObject(file: File): MetadataObject? =
        file.readRootElement { readMetadataObject() }

    private fun XMLStreamReader.readMetadataObject(): MetadataObject? {
        val objectKind = when (localName) {
            "Configuration" -> OnecSources.ObjectKind.CONFIGURATION
            "ExternalDataProcessor" -> OnecSources.ObjectKind.EXTERNAL_DATA_PROCESSOR
            "ExternalReport" -> OnecSources.ObjectKind.EXTERNAL_REPORT
            else -> return null
        }

        forEachChild { tag ->
            if (tag == "name") {
                val name = elementText.trim().ifEmpty { null } ?: return null
                return MetadataObject(objectKind, name)
            }
        }
        return null
    }

    private fun externalObjectsNotOneException(
        project: File,
        objects: List<String>,
    ): InvalidUserDataException = InvalidUserDataException(
        buildString {
            append("The 1C:EDT project '$project' must hold one external data processor or report to build, ")
            append("it holds ${objects.size}")
            if (objects.isEmpty()) {
                appendLine(".")
            } else {
                appendLine(":")
                for (externalObject in objects) {
                    appendLine("* $externalObject")
                }
            }
            append("Put each external data processor or report in a 1C:EDT project of its own.")
        },
    )

    private class ProjectDescription(
        val name: String?,
        val natures: Set<String>,
    ) {
        fun hasNature(nature: String): Boolean =
            natures.any { it == nature || it.endsWith(".$nature") }
    }

    private class MetadataObject(
        val objectKind: OnecSources.ObjectKind,
        val name: String,
    )
}
