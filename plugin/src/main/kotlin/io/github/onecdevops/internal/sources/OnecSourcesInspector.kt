package io.github.onecdevops.internal.sources

import java.io.File

/**
 * Inspects a 1C:Enterprise source directory and extracts [OnecSources].
 */
internal interface OnecSourcesInspector {

    /**
     * Inspects [location] and returns the detected [OnecSources], or `null` if the directory is not recognized.
     */
    fun inspect(location: File): OnecSources?
}

/**
 * An [OnecSourcesInspector] that delegates across all supported source formats.
 */
internal object DefaultOnecSourcesInspector : OnecSourcesInspector {

    private val inspectors: List<OnecSourcesInspector> = listOf(
        EdtSourcesInspector,
        XmlSourcesInspector,
    )

    override fun inspect(location: File): OnecSources? =
        inspectors.firstNotNullOfOrNull { it.inspect(location) }
}
