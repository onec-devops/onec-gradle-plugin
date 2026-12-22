package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.EdtInstallationMetadata
import io.github.onecdevops.installations.InstallationMetadata
import io.github.onecdevops.installations.PlatformInstallationMetadata
import org.gradle.api.GradleException
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves a local tool installation matching an [InstallationSpec] from an [InstallationRegistry].
 */
internal class InstallationQueryService(
    private val registry: InstallationRegistry,
    private val providers: ProviderFactory,
) {

    private val matchingInstallations =
        ConcurrentHashMap<InstallationSpec, InstallationMetadata>()

    /**
     * Returns a lazy [Provider] resolving the newest installation matching [spec].
     */
    fun findMatchingInstallation(
        spec: InstallationSpec,
    ): Provider<InstallationMetadata> =
        providers.provider {
            resolveInstallation(spec)
        }

    private fun resolveInstallation(
        spec: InstallationSpec,
    ): InstallationMetadata =
        matchingInstallations.computeIfAbsent(spec) {
            findInstalledInstallation(it)
                ?: throw GradleException("No installation matching ${it.displayName} found")
        }

    private fun findInstalledInstallation(
        spec: InstallationSpec,
    ): InstallationMetadata? =
        registry.installations.asSequence()
            .map { it.metadata }
            .filter { matchesType(it, spec) }
            .filter { matchesVersion(it.version, spec.version) }
            .maxWithOrNull { first, second ->
                compareVersions(
                    first.version,
                    second.version,
                )
            }

    private fun matchesType(
        metadata: InstallationMetadata,
        spec: InstallationSpec,
    ): Boolean =
        when (spec) {
            is PlatformInstallationSpec -> metadata is PlatformInstallationMetadata
            is EdtInstallationSpec -> metadata is EdtInstallationMetadata
        }

    private fun matchesVersion(actual: String, requested: String): Boolean =
        actual == requested || actual.startsWith("$requested.")

    private fun compareVersions(first: String, second: String): Int {
        val a = first.split('.').map(String::toInt)
        val b = second.split('.').map(String::toInt)

        for (i in 0..<maxOf(a.size, b.size)) {
            val result = a.getOrElse(i) { 0 }
                .compareTo(b.getOrElse(i) { 0 })

            if (result != 0) return result
        }

        return 0
    }
}
