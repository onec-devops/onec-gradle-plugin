package io.github.onecdevops.dsl

import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property

/**
 * A plugin DSL extension for configuring 1C:Enterprise options for the project.
 *
 * This extension is available when the `io.github.onec-devops.onec` plugin is applied in the project.
 *
 * Use the extension in your build script in the `onec` block:
 * ```kotlin
 * onec {
 *     // Your extension configuration
 * }
 * ```
 */
@OnecDsl
public interface OnecExtension {

    /**
     * Configures the 1C:Enterprise platform version for the project.
     *
     * Accepts a full version, for example `8.3.25.1633`, or a prefix, for example `8.3.25`,
     * selecting the newest matching installation.
     *
     * Default: `null`
     */
    public val platformVersion: Property<String>

    /**
     * Configures the 1C:EDT version for building 1C:EDT projects.
     *
     * Accepts a full version, for example `2026.2.2`, or a prefix, for example `2026.2`,
     * selecting the newest matching installation.
     *
     * Default: `null`
     */
    public val edtVersion: Property<String>

    /**
     * Configures the directory containing the 1C:Enterprise sources to build.
     *
     * Default: `src`
     */
    public val sourceDirectory: DirectoryProperty
}

/**
 * Returns the [OnecExtension] registered on this project.
 */
public val Project.onecExtension: OnecExtension
    get() = extensions.getByType(OnecExtension::class.java)
