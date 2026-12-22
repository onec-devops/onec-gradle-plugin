package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.InstallationMetadata
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class InstallationQueryServiceTest {

    private val project by lazy { ProjectBuilder.builder().build() }

    @Test
    fun `selects a platform build by its full version`() {
        val requested = platform("8.3.25.1633")
        val service = queryService(requested, platform("8.3.25.1700"))

        val selected = service.findMatchingInstallation(PlatformInstallationSpec(requested.version)).get()

        assertSame(requested, selected)
    }

    @ParameterizedTest
    @ValueSource(strings = ["8.3.25", "8.3"])
    fun `selects the newest platform build for a version prefix`(requested: String) {
        val service = queryService(
            platform("8.3.9.2309"),
            platform("8.3.25.200"),
            platform("8.3.25.1633"),
            platform("8.5.1.100"),
        )

        val selected = service.findMatchingInstallation(PlatformInstallationSpec(requested)).get()

        assertEquals("8.3.25.1633", selected.version)
    }

    @Test
    fun `requires a prefix to end at a version component boundary`() {
        val service = queryService(platform("8.3.250.1"))

        assertFailsWith<GradleException> {
            service.findMatchingInstallation(PlatformInstallationSpec("8.3.25")).get()
        }
    }

    @Test
    fun `prefers the earlier installation for equal versions`() {
        val first = DefaultPlatformInstallationMetadata("8.3.25.1633", home("first"))
        val second = DefaultPlatformInstallationMetadata(first.version, home("second"))
        val service = queryService(first, second)

        val selected = service.findMatchingInstallation(PlatformInstallationSpec("8.3.25")).get()

        assertSame(first, selected)
    }

    @ParameterizedTest
    @CsvSource("2026.1, 2026.1.3", "2026.2, 2026.2.2")
    fun `selects the newest EDT installation for a version prefix`(requested: String, expected: String) {
        val edtInstallations = listOf("2025.2.6", "2026.1.3", "2026.1.1", "2026.2.2", "2026.2.1")
            .map { DefaultEdtInstallationMetadata(it, home(it)) }
        val service = queryService(*edtInstallations.toTypedArray())

        val selected = service.findMatchingInstallation(EdtInstallationSpec(requested)).get()

        assertEquals(expected, selected.version)
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `ignores a newer installation of the other product`(requestPlatform: Boolean) {
        // Use overlapping version prefixes so only the product type can rule out the newer candidate.
        val platform = platform(if (requestPlatform) "8.3.27.2342" else "8.3.27.2490")
        val edtVersion = if (requestPlatform) "8.3.28" else "8.3.27"
        val edt = DefaultEdtInstallationMetadata(edtVersion, home(edtVersion))
        val service = queryService(platform, edt)
        val spec = if (requestPlatform) PlatformInstallationSpec("8.3") else EdtInstallationSpec("8.3")
        val expected = if (requestPlatform) platform else edt

        val selected = service.findMatchingInstallation(spec).get()

        assertSame(expected, selected)
    }

    private fun queryService(vararg metadata: InstallationMetadata): InstallationQueryService {
        val registry = object : InstallationRegistry {
            override val installations = metadata.map {
                Installation(InstallationLocation.userDefined(it.location.asFile, "test"), it)
            }
        }
        return InstallationQueryService(registry, project.providers)
    }

    private fun platform(version: String) = DefaultPlatformInstallationMetadata(version, home(version))

    private fun home(name: String) =
        project.objects.directoryProperty().fileValue(project.projectDir.resolve(name)).get()
}
