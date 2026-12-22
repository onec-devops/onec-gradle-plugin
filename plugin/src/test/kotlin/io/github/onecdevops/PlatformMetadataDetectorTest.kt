package io.github.onecdevops

import io.github.onecdevops.internal.InstallationLocation
import io.github.onecdevops.internal.PlatformMetadataDetector
import io.github.onecdevops.internal.ibcmdRelativePath
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PlatformMetadataDetectorTest {

    @field:TempDir
    lateinit var root: File

    private val project by lazy { ProjectBuilder.builder().withProjectDir(root).build() }
    private val detector by lazy { PlatformMetadataDetector(project.objects) }

    @Test
    fun `ignores a directory without ibcmd`() {
        val home = root.resolve("8.3.25.1633").apply { mkdirs() }

        val metadata = detector.getMetadata(InstallationLocation.userDefined(home, "test"))

        assertNull(metadata)
    }

    @Test
    fun `reads the version from the installation directory`() {
        val home = root.resolve("8.3.25.1633")
        createIbcmd(home)

        val metadata = detector.getMetadata(InstallationLocation.userDefined(home, "test"))

        assertNotNull(metadata)
        assertEquals("8.3.25.1633", metadata.version)
    }

    @Test
    fun `ignores ibcmd in a directory without a version`() {
        val home = root.resolve("platform")
        createIbcmd(home)

        val metadata = detector.getMetadata(InstallationLocation.userDefined(home, "test"))

        assertNull(metadata)
    }

    private fun createIbcmd(home: File) {
        home.resolve(ibcmdRelativePath()).apply {
            parentFile.mkdirs()
            writeText("")
        }
    }
}
