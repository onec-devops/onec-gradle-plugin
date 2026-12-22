package io.github.onecdevops.installations.internal

import org.gradle.api.provider.ProviderFactory

internal class DefaultInstallationConfiguration(
    private val providers: ProviderFactory,
    override val installationsFromEnvironment: Collection<String> = emptyList(),
    override val installationsFromPaths: Collection<String> = emptyList(),
    override val isAutoDetectEnabled: Boolean = true,
) : InstallationConfiguration {

    override val userHome: String?
        get() = providers.systemProperty("user.home").orNull

    override fun getEnvironmentVariableValue(variableName: String): String? =
        providers.environmentVariable(variableName).orNull
}
