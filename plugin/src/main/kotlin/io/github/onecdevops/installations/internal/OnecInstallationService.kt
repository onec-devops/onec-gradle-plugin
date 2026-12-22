package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.EdtInstallationMetadata
import io.github.onecdevops.installations.PlatformInstallationMetadata
import org.gradle.api.Project
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.Nested
import javax.inject.Inject

/**
 * A shared [BuildService] that discovers and caches local 1C:Enterprise platform and 1C:EDT installations
 * across a build.
 */
internal abstract class OnecInstallationService : BuildService<OnecInstallationService.Parameters> {

    @get:Inject
    protected abstract val providers: ProviderFactory

    @get:Inject
    protected abstract val objects: ObjectFactory

    val platformRegistry: InstallationRegistry by lazy {
        val configuration = parameters.platform.toConfiguration(providers)
        createRegistry(
            configuration = configuration,
            optionalSupplier = PlatformInstallationSupplier(configuration),
            detector = objects.newInstance(PlatformMetadataDetector::class.java),
        )
    }

    val edtRegistry: InstallationRegistry by lazy {
        val configuration = parameters.edt.toConfiguration(providers)
        createRegistry(
            configuration = configuration,
            optionalSupplier = EdtInstallationSupplier(configuration),
            detector = objects.newInstance(EdtMetadataDetector::class.java),
        )
    }

    private val platformQueryService: InstallationQueryService by lazy {
        InstallationQueryService(platformRegistry, providers)
    }

    private val edtQueryService: InstallationQueryService by lazy {
        InstallationQueryService(edtRegistry, providers)
    }

    /**
     * Returns a lazy [Provider] resolving the newest 1C:Enterprise platform installation matching [version].
     */
    fun platformFor(version: String): Provider<PlatformInstallationMetadata> =
        platformQueryService.findMatchingInstallation(PlatformInstallationSpec(version))
            .map { it as PlatformInstallationMetadata }

    /**
     * Returns a lazy [Provider] resolving the newest 1C:EDT installation matching [version].
     */
    fun edtFor(version: String): Provider<EdtInstallationMetadata> =
        edtQueryService.findMatchingInstallation(EdtInstallationSpec(version))
            .map { it as EdtInstallationMetadata }

    private fun InstallationParameters.toConfiguration(providers: ProviderFactory): InstallationConfiguration =
        DefaultInstallationConfiguration(
            providers = providers,
            installationsFromEnvironment = installationsFromEnvironment.get(),
            installationsFromPaths = installationsFromPaths.get(),
            isAutoDetectEnabled = autoDetectEnabled.get(),
        )

    private fun createRegistry(
        configuration: InstallationConfiguration,
        optionalSupplier: InstallationSupplier,
        detector: InstallationMetadataDetector,
    ): InstallationRegistry =
        DefaultInstallationRegistry(
            configuration = configuration,
            suppliers = listOf(
                LocationListInstallationSupplier(configuration),
                EnvironmentVariableListInstallationSupplier(configuration),
            ),
            optionalSuppliers = listOf(optionalSupplier),
            metadataDetectors = listOf(detector),
        )

    companion object {
        const val NAME = "onecInstallations"

        /**
         * Registers the build-scoped [OnecInstallationService] if it is not already registered.
         */
        fun registerIfAbsent(project: Project): Provider<OnecInstallationService> =
            project.gradle.sharedServices.registerIfAbsent(
                NAME,
                OnecInstallationService::class.java,
            ) { spec ->
                spec.parameters.platform.configure(
                    project = project,
                    product = "platform",
                    defaultEnvironmentVariable = "ONEC_HOME",
                )
                spec.parameters.edt.configure(
                    project = project,
                    product = "edt",
                    defaultEnvironmentVariable = "EDT_HOME",
                )
            }

        private fun InstallationParameters.configure(
            project: Project,
            product: String,
            defaultEnvironmentVariable: String,
        ) {
            val prefix = "onec.$product.installations"

            installationsFromEnvironment.set(
                project.providers.gradleProperty("$prefix.fromEnv")
                    .map(::parseList)
                    .orElse(listOf(defaultEnvironmentVariable))
            )
            installationsFromPaths.set(
                project.providers.gradleProperty("$prefix.paths")
                    .map(::parseList)
                    .orElse(emptyList())
            )
            autoDetectEnabled.set(
                project.providers.gradleProperty("$prefix.auto-detect")
                    .map(String::toBoolean)
                    .orElse(true)
            )
        }

        private fun parseList(value: String): List<String> =
            value.split(',')
                .map(String::trim)
                .filter(String::isNotEmpty)
    }

    interface Parameters : BuildServiceParameters {

        @get:Nested
        val platform: InstallationParameters

        @get:Nested
        val edt: InstallationParameters
    }

    interface InstallationParameters {

        val installationsFromEnvironment: ListProperty<String>
        val installationsFromPaths: ListProperty<String>
        val autoDetectEnabled: Property<Boolean>
    }
}
