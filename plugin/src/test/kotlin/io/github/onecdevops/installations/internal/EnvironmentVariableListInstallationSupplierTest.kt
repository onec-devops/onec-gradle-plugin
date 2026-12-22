package io.github.onecdevops.installations.internal

import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class EnvironmentVariableListInstallationSupplierTest {

    @Test
    fun `skips missing and blank environment variables`() {
        val first = File("1C Platform/8.3.27.2490")
        val second = File("1C Platform/8.3.27.2342")
        val configuration = mockk<InstallationConfiguration>()
        every { configuration.installationsFromEnvironment } returns listOf("FIRST", "MISSING", "BLANK", "SECOND")
        every { configuration.getEnvironmentVariableValue("FIRST") } returns first.path
        every { configuration.getEnvironmentVariableValue("MISSING") } returns null
        every { configuration.getEnvironmentVariableValue("BLANK") } returns "   "
        every { configuration.getEnvironmentVariableValue("SECOND") } returns "$second"
        val supplier = EnvironmentVariableListInstallationSupplier(configuration)

        val candidates = supplier.get()

        assertEquals(listOf(first, second), candidates.map { it.location })
    }

    @Test
    fun `records the source variable for each path`() {
        val first = File("1C Platform/8.3.27.2490")
        val second = File("1C Platform/8.3.27.2342")
        val configuration = mockk<InstallationConfiguration>()
        every { configuration.installationsFromEnvironment } returns listOf("FIRST", "SECOND")
        every { configuration.getEnvironmentVariableValue("FIRST") } returns "$first"
        every { configuration.getEnvironmentVariableValue("SECOND") } returns "$second"
        val supplier = EnvironmentVariableListInstallationSupplier(configuration)

        val candidates = supplier.get()

        assertEquals(
            listOf(
                first to "environment variable 'FIRST'",
                second to "environment variable 'SECOND'",
            ),
            candidates.map { it.location to it.source },
        )
    }
}
