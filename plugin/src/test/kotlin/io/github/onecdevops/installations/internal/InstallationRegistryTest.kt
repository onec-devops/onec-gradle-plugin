package io.github.onecdevops.installations.internal

import io.github.onecdevops.installations.PlatformInstallationMetadata
import org.gradle.api.logging.LogLevel
import org.gradle.internal.logging.events.LogEvent
import org.gradle.internal.logging.events.OutputEventListener
import org.gradle.internal.logging.slf4j.OutputEventListenerBackedLoggerContext
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class InstallationRegistryTest {

    @field:TempDir
    lateinit var root: File

    private val project by lazy { ProjectBuilder.builder().withProjectDir(root).build() }

    @Test
    fun `discovers installations under an explicitly configured parent`() {
        val first = install("first")
        val second = install("second")
        root.resolve("unrecognized").mkdir()

        val found = registry(root).installations

        assertEquals(listOf(first, second), found.map { it.location.location })
    }

    @Test
    fun `accepts an explicitly configured installation root`() {
        val home = install("first")
        install("second")

        val found = registry(home).installations

        assertEquals(listOf(home), found.map { it.location.location })
    }

    @Test
    fun `accepts a symbolic link to an installation`() {
        val home = install("first")
        val link = root.resolve("current").toPath()
        try {
            Files.createSymbolicLink(link, home.toPath())
        } catch (e: IOException) {
            assumeTrue(false, "symbolic links cannot be created here: $e")
        }

        val found = registry(link.toFile()).installations.single()

        assertEquals(home.toPath().toRealPath(), found.location.location.toPath().toRealPath())
    }

    @Test
    fun `reports an installation found through its path and symbolic link once`() {
        val home = install("8.3.27.2490")
        val link = root.resolve("current").toPath()
        try {
            Files.createSymbolicLink(link, home.toPath())
        } catch (e: IOException) {
            assumeTrue(false, "symbolic links cannot be created here: $e")
        }

        val found = registry(home, link.toFile()).installations

        assertEquals(listOf(home), found.map { it.location.location })
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `caches discovery results including an empty list`(hasInstallation: Boolean) {
        val home = if (hasInstallation) install("8.3.27.2490") else root.resolve("missing")
        val expected = if (hasInstallation) listOf(home) else emptyList()
        var supplierCalls = 0
        val registry = registry(home, onSupply = { supplierCalls++ })

        val first = registry.installations
        val second = registry.installations

        assertEquals(expected, first.map { it.location.location })
        assertEquals(first, second)
        assertEquals(1, supplierCalls)
    }

    @Test
    fun `reports an installation found through its root and parent once`() {
        val home = install("first")

        val found = registry(home, root).installations

        assertEquals(listOf(home), found.map { it.location.location })
    }

    @ParameterizedTest(name = "use parent directory: {0}")
    @ValueSource(booleans = [false, true])
    fun `prefers explicit paths over auto-detection`(useParent: Boolean) {
        val home = install("first")
        val explicitPath = if (useParent) root else home
        val registry = registry(explicitPath, autoDetected = listOf(home))

        val found = registry.installations.single()

        assertEquals("test", found.location.source)
    }

    @Test
    fun `continues discovery after a candidate cannot be canonicalized`() {
        val broken = object : File(root.path, "broken") {
            override fun getCanonicalFile(): File = throw IOException("Cannot resolve candidate")
        }
        val home = install("first")
        val registry = registry(broken, home)

        val found = registry.installations

        assertEquals(listOf(home), found.map { it.location.location })
    }

    @ParameterizedTest(name = "autoDetected={0} logs {1}")
    @CsvSource("false, WARN", "true, INFO")
    fun `logs an invalid path at the level appropriate to its source`(
        autoDetected: Boolean,
        expectedLevel: LogLevel,
    ) {
        val missing = root.resolve("missing")
        val registry = if (autoDetected) registry(autoDetected = listOf(missing)) else registry(missing)
        val events = mutableListOf<LogEvent>()
        val missingPath = missing.canonicalPath
        val logging = LoggerFactory.getILoggerFactory() as OutputEventListenerBackedLoggerContext
        val previousLevel = logging.level
        val previousListener = logging.outputEventListener

        try {
            logging.level = LogLevel.INFO
            logging.outputEventListener = OutputEventListener { event ->
                if (event is LogEvent && event.message.contains(missingPath)) {
                    events.add(event)
                } else {
                    previousListener.onOutput(event)
                }
            }

            registry.installations
        } finally {
            logging.outputEventListener = previousListener
            logging.level = previousLevel
        }

        assertEquals(listOf(expectedLevel), events.map { it.logLevel })
    }

    private fun registry(
        vararg paths: File,
        autoDetected: List<File> = emptyList(),
        onSupply: () -> Unit = {},
    ): DefaultInstallationRegistry {
        val supplier = object : InstallationSupplier {
            override val sourceName = "test"
            override fun get(): Set<InstallationLocation> {
                onSupply()
                return paths.map { InstallationLocation.userDefined(it, sourceName) }.toSet()
            }
        }
        val detector = object : InstallationMetadataDetector {
            override fun getMetadata(location: InstallationLocation): PlatformInstallationMetadata? {
                if (!location.location.resolve("installation.marker").isFile) return null
                val home = project.objects.directoryProperty().fileValue(location.location).get()
                return DefaultPlatformInstallationMetadata("8.3.25.1633", home)
            }
        }
        val autoSupplier = object : InstallationSupplier {
            override val sourceName = "auto"
            override fun get() = autoDetected.map { InstallationLocation.autoDetected(it, sourceName) }.toSet()
        }
        return DefaultInstallationRegistry(
            configuration = DefaultInstallationConfiguration(project.providers),
            suppliers = listOf(supplier),
            optionalSuppliers = listOf(autoSupplier),
            metadataDetectors = listOf(detector),
        )
    }

    private fun install(name: String): File =
        root.resolve(name).apply {
            mkdirs()
            resolve("installation.marker").writeText("")
        }.toPath().toRealPath().toFile()
}
