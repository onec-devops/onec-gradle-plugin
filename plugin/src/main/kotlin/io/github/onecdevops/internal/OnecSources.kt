package io.github.onecdevops.internal

import java.io.File

/** Describes the source layout, metadata object kind, and name detected in a 1C source directory. */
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

internal data class EdtSources(
    override val location: File,
    override val objectKind: OnecSources.ObjectKind,
    override val name: String,
    val projectName: String,
) : OnecSources
