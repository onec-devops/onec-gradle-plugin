package io.github.onecdevops.installations.internal

/**
 * Configuration for discovering local tool installations.
 */
internal interface InstallationConfiguration {

    /**
     * Environment variable names that may point to installation locations.
     */
    val installationsFromEnvironment: Collection<String>

    /**
     * Explicitly configured installation paths.
     */
    val installationsFromPaths: Collection<String>

    /**
     * Whether standard installation directories are searched automatically.
     */
    val isAutoDetectEnabled: Boolean

    /**
     * The current user's home directory, or `null` if unavailable.
     */
    val userHome: String?

    /**
     * Returns the value of the environment variable named [variableName], or `null` if it is not set.
     */
    fun getEnvironmentVariableValue(variableName: String): String?
}
