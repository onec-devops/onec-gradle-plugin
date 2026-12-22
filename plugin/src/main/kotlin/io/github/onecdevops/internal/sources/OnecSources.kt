package io.github.onecdevops.internal.sources

import java.io.File

/**
 * A detected 1C:Enterprise source directory and its metadata.
 */
internal sealed interface OnecSources {
    val location: File
    val objectKind: ObjectKind
    val name: String

    enum class ObjectKind(val fileExtension: String) {
        CONFIGURATION("cf"),
        EXTENSION("cfe"),
        EXTERNAL_DATA_PROCESSOR("epf"),
        EXTERNAL_REPORT("erf"),
    }
}

internal data class XmlSources(
    override val location: File,
    override val objectKind: OnecSources.ObjectKind,
    override val name: String,
) : OnecSources

/**
 * A 1C:EDT project source directory.
 *
 * @property projectName the Eclipse project name declared in `.project`
 */
internal data class EdtSources(
    override val location: File,
    override val objectKind: OnecSources.ObjectKind,
    override val name: String,
    val projectName: String,
) : OnecSources
