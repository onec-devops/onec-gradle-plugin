package io.github.onecdevops.installations.internal

import io.github.onecdevops.internal.os.executableName
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallationLookupTest {

    @field:TempDir
    lateinit var root: File

    @Test
    fun `selects an EDT Start installation from a configured parent directory`() {
        installEdt("2026.1.1")
        val expected = installEdt("2026.1.3")
        installEdt("2026.2.2")
        val project = ProjectBuilder.builder().withProjectDir(root).build()
        val configuration = DefaultInstallationConfiguration(
            project.providers, installationsFromPaths = listOf(root.path)
        )
        val registry = DefaultInstallationRegistry(
            configuration = configuration,
            suppliers = listOf(LocationListInstallationSupplier(configuration)),
            optionalSuppliers = emptyList(),
            metadataDetectors = listOf(EdtMetadataDetector(project.objects)),
        )
        val service = InstallationQueryService(registry, project.providers)

        val selected = service.findMatchingInstallation(EdtInstallationSpec("2026.1")).get()

        assertEquals(expected.canonicalFile, selected.location.asFile)
    }

    private fun installEdt(version: String): File = root.resolve("1C_EDT $version/1cedt").apply {
        resolve("configuration").mkdirs()
        resolve("configuration/config.ini").writeText("product.version=$version\n")
        resolve(executableName("1cedtcli")).writeText("")
    }
}
