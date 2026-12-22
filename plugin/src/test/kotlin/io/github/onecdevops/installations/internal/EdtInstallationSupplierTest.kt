package io.github.onecdevops.installations.internal

import io.github.onecdevops.internal.os.OperatingSystem
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EdtInstallationSupplierTest {

    @field:TempDir
    lateinit var root: File

    @Test
    fun `finds candidates in the components and EDT Start directories on Windows`() {
        val componentDirectory = directory("Program Files/1C/1CE/components/2026.1.3")
        val x86ComponentDirectory = directory("Program Files (x86)/1C/1CE/components/2026.1.2")
        val edtStartDirectory = directory("Local/1C/1cedtstart/installations/2026.1.3")
        val supplier = EdtInstallationSupplier(windowsConfiguration(), OperatingSystem.WINDOWS)

        val candidates = supplier.get()

        assertEquals(
            setOf(componentDirectory, x86ComponentDirectory, edtStartDirectory),
            candidates.map { it.location }.toSet()
        )
    }

    @ParameterizedTest(name = "search directory exists: {0}")
    @ValueSource(booleans = [true, false])
    fun `returns no candidates from Windows EDT search directories without installations`(exists: Boolean) {
        if (exists) directory("Program Files/1C/1CE/components")
        val supplier = EdtInstallationSupplier(windowsConfiguration(), OperatingSystem.WINDOWS)

        val candidates = supplier.get()

        assertTrue(candidates.isEmpty())
    }

    private fun windowsConfiguration(): InstallationConfiguration = mockk {
        every { getEnvironmentVariableValue("ProgramFiles") } returns root.resolve("Program Files").path
        every { getEnvironmentVariableValue("ProgramFiles(x86)") } returns root.resolve("Program Files (x86)").path
        every { getEnvironmentVariableValue("LOCALAPPDATA") } returns root.resolve("Local").path
    }

    private fun directory(path: String): File = root.resolve(path).apply { mkdirs() }
}
