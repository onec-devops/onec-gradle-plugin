package io.github.onecdevops

import io.github.onecdevops.internal.EdtMetadataDetector
import io.github.onecdevops.internal.InstallationLocation
import io.github.onecdevops.internal.executableName
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class EdtMetadataDetectorTest {

    @field:TempDir
    lateinit var root: File

    private val detector by lazy { EdtMetadataDetector(ProjectBuilder.builder().withProjectDir(root).build().objects) }

    @Test
    fun `reads the product version from config ini`() {
        val home = install(root.resolve("edt"), "2026.1.3")
        home.resolve("configuration/config.ini").writeText("product.version=2026.1.3\neclipse.buildId=2025.2.1.25\n")

        val metadata = detect(home)

        assertNotNull(metadata)
        assertEquals("2026.1.3", metadata.version)
    }

    @Test
    fun `recognizes the EDT Start version directory`() {
        val versionDirectory = root.resolve("1C_EDT 2026.1")
        val home = install(versionDirectory.resolve("1cedt"), "2026.1.3")

        val metadata = detect(versionDirectory)

        assertNotNull(metadata)
        assertEquals(home.canonicalFile, metadata.location.asFile)
    }

    @Test
    fun `reads the nested EDT Start configuration when both directories contain one`() {
        install(root, "2026.1.1")
        install(root.resolve("1cedt"), "2026.1.3")

        val metadata = detect(root)

        assertNotNull(metadata)
        assertEquals("2026.1.3", metadata.version)
    }

    @Test
    fun `ignores EDT when config ini has no product version`() {
        val home = install(root, "2026.1.3")
        home.resolve("configuration/config.ini").writeText("eclipse.buildId=2026.1.3.25\n")

        val metadata = detect(home)

        assertNull(metadata)
    }

    private fun detect(home: File) = detector.getMetadata(InstallationLocation.userDefined(home, "test"))

    private fun install(home: File, version: String): File = home.apply {
        resolve("configuration").mkdirs()
        resolve("configuration/config.ini").writeText("product.version=$version\neclipse.buildId=$version.25\n")
        resolve(executableName("1cedtcli")).writeText("")
    }
}
