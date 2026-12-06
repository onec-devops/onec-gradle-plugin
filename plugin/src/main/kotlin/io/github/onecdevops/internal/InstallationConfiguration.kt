package io.github.onecdevops.internal

/** Defines the sources to consult when looking for local installations. */
internal interface InstallationConfiguration {

    val installationsFromEnvironment: Collection<String>
    val installationsFromPaths: Collection<String>
    val isAutoDetectEnabled: Boolean
    val userHome: String?

    fun getEnvironmentVariableValue(variableName: String): String?
}
