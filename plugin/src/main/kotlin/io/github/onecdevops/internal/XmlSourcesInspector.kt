package io.github.onecdevops.internal

import java.io.File
import javax.xml.stream.XMLStreamReader

/** Inspects a 1C XML dump directory and extracts its metadata description. */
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
