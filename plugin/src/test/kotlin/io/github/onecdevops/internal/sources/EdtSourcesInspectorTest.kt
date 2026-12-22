package io.github.onecdevops.internal.sources

import org.gradle.api.InvalidUserDataException
import org.junit.jupiter.api.io.TempDir
import java.io.File
import javax.xml.stream.XMLStreamException
import kotlin.test.*

class EdtSourcesInspectorTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `lists the external objects of a 1C EDT project that holds several`() {
        val dir = createExternalObjectsProject("several")
        writeFile(dir.resolve("src/ExternalDataProcessors/DataProcessor/DataProcessor.mdo"), "<ExternalDataProcessor/>")
        writeFile(dir.resolve("src/ExternalReports/Report/Report.mdo"), "<ExternalReport/>")

        val failure = assertFailsWith<InvalidUserDataException> { EdtSourcesInspector.inspect(dir) }

        assertEquals(
            """
            The 1C:EDT project '$dir' must hold one external data processor or report to build, it holds 2:
            * ExternalDataProcessors/DataProcessor
            * ExternalReports/Report
            Put each external data processor or report in a 1C:EDT project of its own.
            """.trimIndent(),
            failure.message
        )
    }

    @Test
    fun `reports a 1C EDT project that holds no external objects`() {
        val dir = createExternalObjectsProject("empty-external-objects")

        val failure = assertFailsWith<InvalidUserDataException> { EdtSourcesInspector.inspect(dir) }

        assertEquals(
            """
            The 1C:EDT project '$dir' must hold one external data processor or report to build, it holds 0.
            Put each external data processor or report in a 1C:EDT project of its own.
            """.trimIndent(),
            failure.message
        )
    }

    @Test
    fun `inspects 1C EDT external data processor metadata from mdo and project name separately`() {
        val dir = tempDir.resolve("edt-processor")
        writeFile(dir.resolve("DT-INF/PROJECT.PMF"), "Manifest-Version: 1.0")
        writeFile(
            dir.resolve(".project"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <projectDescription>
                <buildSpec>
                    <buildCommand>
                        <name>org.eclipse.xtext.ui.shared.xtextBuilder</name>
                    </buildCommand>
                </buildSpec>
                <name>
                    V8ExtensionNature
                </name>
                <!-- <nature>com._1c.g5.v8.dt.core.V8ExtensionNature</nature> -->
                <natures>
                    <nature>com._1c.g5.v8.dt.core.V8ExternalObjectsNature</nature>
                </natures>
            </projectDescription>
            """
        )
        writeFile(
            dir.resolve("src/ExternalDataProcessors/MyProcessor/MyProcessor.mdo"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <mdclass:ExternalDataProcessor xmlns:mdclass="http://g5.1c.ru/v8/dt/metadata/mdclass" uuid="1">
                <producedTypes/>
                <name>
                    MyProcessor
                </name>
                <attributes><name>IgnoredAttribute</name></attributes>
            </mdclass:ExternalDataProcessor>
            """
        )

        val sources = assertNotNull(EdtSourcesInspector.inspect(dir))

        assertEquals(OnecSources.ObjectKind.EXTERNAL_DATA_PROCESSOR, sources.objectKind)
        assertEquals("MyProcessor", sources.name)
        assertEquals("V8ExtensionNature", sources.projectName)
        assertEquals("epf", sources.objectKind.fileExtension)
    }

    @Test
    fun `inspects 1C EDT extension metadata name from Configuration mdo and stops after name`() {
        val dir = tempDir.resolve("edt-extension")
        writeFile(dir.resolve("DT-INF/PROJECT.PMF"), "Manifest-Version: 1.0")
        writeFile(
            dir.resolve(".project"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <projectDescription>
                <name>extension-project</name>
                <natures>
                    <nature>com._1c.g5.v8.dt.core.V8ExtensionNature</nature>
                </natures>
            </projectDescription>
            """
        )
        writeFile(
            dir.resolve("src/Configuration/Configuration.mdo"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <mdclass:Configuration xmlns:mdclass="http://g5.1c.ru/v8/dt/metadata/mdclass" uuid="2">
                <containedObjects/>
                <name>MyExtension</name>
                <catalogs><unclosed-trailing-content>
            """
        )

        val sources = assertNotNull(EdtSourcesInspector.inspect(dir))

        assertEquals(OnecSources.ObjectKind.EXTENSION, sources.objectKind)
        assertEquals("MyExtension", sources.name)
        assertEquals("extension-project", sources.projectName)
        assertEquals("cfe", sources.objectKind.fileExtension)
    }

    @Test
    fun `returns null when directory is not a valid 1C EDT project`() {
        val emptyDir = tempDir.resolve("empty").apply { mkdirs() }
        val namelessProjectDir = tempDir.resolve("nameless-edt")
        writeFile(namelessProjectDir.resolve("DT-INF/PROJECT.PMF"), "Manifest-Version: 1.0")
        writeFile(namelessProjectDir.resolve(".project"), "<projectDescription/>")

        assertNull(EdtSourcesInspector.inspect(emptyDir))
        assertNull(EdtSourcesInspector.inspect(namelessProjectDir))
    }

    @Test
    fun `does not expand external entities when parsing XML`() {
        val secret = writeFile(tempDir.resolve("secret.txt"), "TOP_SECRET")
        val dir = tempDir.resolve("xxe")
        writeFile(dir.resolve("DT-INF/PROJECT.PMF"), "Manifest-Version: 1.0")
        writeFile(
            dir.resolve(".project"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE projectDescription [
                <!ENTITY xxe SYSTEM "${secret.toURI()}">
            ]>
            <projectDescription>
                <name>&xxe;</name>
            </projectDescription>
            """
        )

        assertFailsWith<XMLStreamException> {
            EdtSourcesInspector.inspect(dir)
        }
    }

    private fun createExternalObjectsProject(name: String): File = tempDir.resolve(name).apply {
        writeFile(resolve("DT-INF/PROJECT.PMF"), "Manifest-Version: 1.0")
        writeFile(
            resolve(".project"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <projectDescription>
                <name>$name</name>
                <natures>
                    <nature>com._1c.g5.v8.dt.core.V8ExternalObjectsNature</nature>
                </natures>
            </projectDescription>
            """
        )
    }

    private fun writeFile(file: File, content: String): File = file.apply {
        parentFile.mkdirs()
        writeText(content.trimIndent())
    }
}
