package io.github.onecdevops.internal.sources

import io.github.onecdevops.internal.io.firstChildTag
import io.github.onecdevops.internal.io.forEachChild
import io.github.onecdevops.internal.io.readRootElement
import io.github.onecdevops.internal.io.stepIntoChild
import java.io.File
import javax.xml.stream.XMLStreamReader

/**
 * An [OnecSourcesInspector] for 1C:Enterprise XML dumps.
 */
internal object XmlSourcesInspector : OnecSourcesInspector {

    override fun inspect(location: File): XmlSources? {
        val configurationFile = File(location, "Configuration.xml")
        val metadata = if (configurationFile.isFile) {
            readMetadataObject(configurationFile)
        } else {
            location.listFiles { it.isFile && it.extension == "xml" }
                .orEmpty()
                .sorted()
                .firstNotNullOfOrNull { file ->
                    readMetadataObject(file)?.takeIf { metadata ->
                        metadata.objectKind == OnecSources.ObjectKind.EXTERNAL_DATA_PROCESSOR ||
                            metadata.objectKind == OnecSources.ObjectKind.EXTERNAL_REPORT
                    }
                }
        } ?: return null

        return XmlSources(
            location = location,
            objectKind = metadata.objectKind,
            name = metadata.name,
        )
    }

    private fun readMetadataObject(file: File): MetadataObject? =
        file.readRootElement { readMetadataObject() }

    private fun XMLStreamReader.readMetadataObject(): MetadataObject? {
        if (localName != "MetaDataObject") return null
        val baseKind = when (firstChildTag()) {
            "Configuration" -> OnecSources.ObjectKind.CONFIGURATION
            "ExternalDataProcessor" -> OnecSources.ObjectKind.EXTERNAL_DATA_PROCESSOR
            "ExternalReport" -> OnecSources.ObjectKind.EXTERNAL_REPORT
            else -> return null
        }
        if (!stepIntoChild("Properties")) return null

        var name: String? = null
        var isExtension = false
        forEachChild { tag ->
            when (tag) {
                "Name" -> name = elementText.trim().ifEmpty { null }
                "ConfigurationExtensionPurpose" -> isExtension = true
            }
        }
        val resolvedName = name ?: return null
        val objectKind = if (baseKind == OnecSources.ObjectKind.CONFIGURATION && isExtension) {
            OnecSources.ObjectKind.EXTENSION
        } else {
            baseKind
        }
        return MetadataObject(objectKind, resolvedName)
    }

    private class MetadataObject(
        val objectKind: OnecSources.ObjectKind,
        val name: String,
    )
}
