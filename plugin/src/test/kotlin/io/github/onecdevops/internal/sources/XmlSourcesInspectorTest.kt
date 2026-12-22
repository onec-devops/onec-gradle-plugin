package io.github.onecdevops.internal.sources

import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class XmlSourcesInspectorTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `detects XML external data processor name and kind while ignoring comments and non-metadata XML`() {
        val dir = tempDir.resolve("processor")
        writeFile(
            dir.resolve("ConfigDumpInfo.xml"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <ConfigDumpInfo>
                <ExternalReport/>
            </ConfigDumpInfo>
            """
        )
        writeFile(
            dir.resolve("DataProcessor.xml"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <!-- <ExternalReport uuid="ignored"/> -->
            <MetaDataObject xmlns="http://v8.1c.ru/8.3/MDClasses">
                <ExternalDataProcessor
                    uuid="08afd0d3-8764-4c38-b2ce-853e02666aee">
                    <Properties>
                        <Name>MyProcessor</Name>
                    </Properties>
                </ExternalDataProcessor>
            </MetaDataObject>
            """
        )

        val sources = assertNotNull(XmlSourcesInspector.inspect(dir))

        assertEquals(OnecSources.ObjectKind.EXTERNAL_DATA_PROCESSOR, sources.objectKind)
        assertEquals("epf", sources.objectKind.fileExtension)
        assertEquals("MyProcessor", sources.name)
    }

    @Test
    fun `detects XML external report name and kind`() {
        val dir = tempDir.resolve("report")
        writeFile(
            dir.resolve("Report.xml"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <MetaDataObject xmlns="http://v8.1c.ru/8.3/MDClasses">
                <ExternalReport>
                    <Properties>
                        <Name>MyReport</Name>
                    </Properties>
                </ExternalReport>
            </MetaDataObject>
            """
        )

        val sources = assertNotNull(XmlSourcesInspector.inspect(dir))

        assertEquals(OnecSources.ObjectKind.EXTERNAL_REPORT, sources.objectKind)
        assertEquals("erf", sources.objectKind.fileExtension)
        assertEquals("MyReport", sources.name)
    }

    @Test
    fun `detects XML extension configuration and stops reading after Properties`() {
        val dir = tempDir.resolve("extension")
        writeFile(
            dir.resolve("Configuration.xml"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <MetaDataObject xmlns="http://v8.1c.ru/8.3/MDClasses">
                <Configuration uuid="1">
                    <Properties>
                        <Name>
                            MyExtension
                        </Name>
                        <Nested><Name>WrongName</Name></Nested>
                        <ConfigurationExtensionPurpose>Customization</ConfigurationExtensionPurpose>
                    </Properties>
                    <ChildObjects><unclosed-trailing-content>
            """
        )

        val sources = assertNotNull(XmlSourcesInspector.inspect(dir))

        assertEquals(OnecSources.ObjectKind.EXTENSION, sources.objectKind)
        assertEquals("cfe", sources.objectKind.fileExtension)
        assertEquals("MyExtension", sources.name)
    }

    @Test
    fun `detects plain XML configuration name while ignoring commented extension tags`() {
        val dir = tempDir.resolve("configuration")
        writeFile(
            dir.resolve("Configuration.xml"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <MetaDataObject xmlns="http://v8.1c.ru/8.3/MDClasses">
                <Configuration uuid="2">
                    <Properties>
                        <Name>MyConfig</Name>
                        <!-- <ConfigurationExtensionPurpose>Customization</ConfigurationExtensionPurpose> -->
                    </Properties>
                    <ChildObjects/>
                </Configuration>
            </MetaDataObject>
            """
        )

        val sources = assertNotNull(XmlSourcesInspector.inspect(dir))

        assertEquals(OnecSources.ObjectKind.CONFIGURATION, sources.objectKind)
        assertEquals("cf", sources.objectKind.fileExtension)
        assertEquals("MyConfig", sources.name)
    }

    @Test
    fun `returns null when directory does not contain valid XML sources`() {
        val emptyDir = tempDir.resolve("empty").apply { mkdirs() }
        val namelessXmlDir = tempDir.resolve("nameless")
        writeFile(
            namelessXmlDir.resolve("Configuration.xml"),
            """
            <?xml version="1.0" encoding="UTF-8"?>
            <MetaDataObject xmlns="http://v8.1c.ru/8.3/MDClasses">
                <Configuration><Properties/></Configuration>
            </MetaDataObject>
            """
        )

        assertNull(XmlSourcesInspector.inspect(emptyDir))
        assertNull(XmlSourcesInspector.inspect(namelessXmlDir))
    }

    private fun writeFile(file: File, content: String): File = file.apply {
        parentFile.mkdirs()
        writeText(content.trimIndent())
    }
}
