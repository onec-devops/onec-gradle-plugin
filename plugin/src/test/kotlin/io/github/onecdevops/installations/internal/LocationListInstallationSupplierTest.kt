package io.github.onecdevops.installations.internal

import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class LocationListInstallationSupplierTest {

    @Test
    fun `trims whitespace around a configured path`() {
        val home = File("1C Platform/8.3.27.2490")
        val configuration = mockk<InstallationConfiguration>()
        every { configuration.installationsFromPaths } returns listOf(" $home ")
        val supplier = LocationListInstallationSupplier(configuration)

        val candidates = supplier.get()

        assertEquals(listOf(home), candidates.map { it.location })
    }

    @Test
    fun `skips empty and blank entries in configured paths`() {
        val home = File("1C Platform/8.3.27.2342")
        val configuration = mockk<InstallationConfiguration>()
        every { configuration.installationsFromPaths } returns listOf("", home.path, "   ")
        val supplier = LocationListInstallationSupplier(configuration)

        val candidates = supplier.get()

        assertEquals(listOf(home), candidates.map { it.location })
    }
}
