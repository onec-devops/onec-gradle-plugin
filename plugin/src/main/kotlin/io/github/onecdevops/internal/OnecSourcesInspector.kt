package io.github.onecdevops.internal

import java.io.File

/** Inspects a 1C source directory and extracts its metadata description. */
internal interface OnecSourcesInspector {

    fun inspect(location: File): OnecSources?
}

/** Dispatches source inspection across supported 1C source formats. */
internal object DefaultOnecSourcesInspector : OnecSourcesInspector {

    private val inspectors: List<OnecSourcesInspector> = listOf(
        EdtSourcesInspector,
        XmlSourcesInspector,
    )

    override fun inspect(location: File): OnecSources? =
        inspectors.firstNotNullOfOrNull { it.inspect(location) }
}
