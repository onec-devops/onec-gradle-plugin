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

class PlatformInstallationSupplierTest {

    @field:TempDir
    lateinit var root: File

    @Test
    fun `finds platform installations in system-wide and per-user Windows directories`() {
        val installations = listOf(
            directory("Program Files/1cv8/8.3.27.2490"),
            directory("Program Files (x86)/1cv8/8.3.27.2342"),
            directory("Local/Programs/1cv8/8.3.27.2490"),
            directory("Local/Programs/1cv8_x86/8.3.27.2342"),
            directory("Local/Programs/1cv8_x64/8.3.27.2490"),
        )
        root.resolve("Program Files/1cv8/readme.txt").writeText("Not an installation directory")
        val supplier = PlatformInstallationSupplier(windowsConfiguration(), OperatingSystem.WINDOWS)

        val candidates = supplier.get()

        assertEquals(installations.toSet(), candidates.map { it.location }.toSet())
    }

    @ParameterizedTest(name = "search directory exists: {0}")
    @ValueSource(booleans = [true, false])
    fun `returns no candidates from Windows platform search directories without installations`(exists: Boolean) {
        if (exists) directory("Program Files/1cv8")
        val supplier = PlatformInstallationSupplier(windowsConfiguration(), OperatingSystem.WINDOWS)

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
