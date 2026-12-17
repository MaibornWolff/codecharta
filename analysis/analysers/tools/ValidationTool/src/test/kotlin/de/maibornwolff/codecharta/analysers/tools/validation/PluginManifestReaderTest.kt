package de.maibornwolff.codecharta.analysers.tools.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PluginManifestReaderTest {
    @TempDir
    lateinit var directory: File

    @Test
    fun `should read the id, version and declared lens of a plugin`() {
        // Arrange
        val pluginFile = writePluginPackage(directory, REPORT_MANIFEST)

        // Act
        val manifest = PluginManifestReader.read(pluginFile)

        // Assert
        assertThat(manifest.id).isEqualTo("report")
        assertThat(manifest.version).isEqualTo("1.4.0")
        assertThat(manifest.lens!!.dataVersion).isEqualTo(1)
        assertThat(manifest.lens!!.nodeSchema).isNotNull()
        assertThat(manifest.lens!!.dataSchema).isNotNull()
    }

    @Test
    fun `should read a plugin that declares no lens`() {
        // Arrange
        val pluginFile = writePluginPackage(directory, """{"id":"viewer","name":"Viewer","version":"1.0.0","apiVersion":1}""")

        // Act
        val manifest = PluginManifestReader.read(pluginFile)

        // Assert
        assertThat(manifest.lens).isNull()
    }

    @Test
    fun `should read a lens that declares only node entries`() {
        // Arrange
        val manifest = """{"id":"tags","name":"Tags","version":"1.0.0","apiVersion":1,"lens":{"dataVersion":3,"nodeSchema":true}}"""

        // Act
        val lens = PluginManifestReader.read(writePluginPackage(directory, manifest)).lens!!

        // Assert
        assertThat(lens.dataVersion).isEqualTo(3)
        assertThat(lens.nodeSchema).isNotNull()
        assertThat(lens.dataSchema).isNull()
    }

    @Test
    fun `should refuse a file that is no plugin package and name it`() {
        // Arrange
        val notAZip = File(directory, "broken.ccplugin").apply { writeText("not a zip") }

        // Act
        val thrown = assertThrows<InvalidPluginException> { PluginManifestReader.read(notAZip) }

        // Assert
        assertThat(thrown.message).contains("broken.ccplugin")
    }

    @Test
    fun `should refuse a plugin package without a manifest at its root`() {
        // Arrange
        val pluginFile = writePluginPackage(directory, REPORT_MANIFEST, manifestEntry = "nested/plugin.json")

        // Act
        val thrown = assertThrows<InvalidPluginException> { PluginManifestReader.read(pluginFile) }

        // Assert
        assertThat(thrown.message).contains("plugin.json")
    }

    @Test
    fun `should refuse a manifest that is no JSON`() {
        // Arrange
        val pluginFile = writePluginPackage(directory, "{ not json")

        // Act + Assert
        assertThrows<InvalidPluginException> { PluginManifestReader.read(pluginFile) }
    }

    @Test
    fun `should refuse a manifest whose id is no valid plugin id`() {
        // Arrange
        val pluginFile = writePluginPackage(directory, REPORT_MANIFEST.replace("\"report\"", "\"Report_1\""))

        // Act
        val thrown = assertThrows<InvalidPluginException> { PluginManifestReader.read(pluginFile) }

        // Assert
        assertThat(thrown.message).contains("id")
    }

    @Test
    fun `should refuse a manifest whose api version is no integer`() {
        // Arrange
        val pluginFile = writePluginPackage(directory, REPORT_MANIFEST.replace("\"apiVersion\": 1", "\"apiVersion\": \"1\""))

        // Act
        val thrown = assertThrows<InvalidPluginException> { PluginManifestReader.read(pluginFile) }

        // Assert
        assertThat(thrown.message).contains("apiVersion")
    }

    @Test
    fun `should refuse a lens without a data version`() {
        // Arrange
        val pluginFile = writePluginPackage(directory, REPORT_MANIFEST.replace("\"dataVersion\": 1,", ""))

        // Act
        val thrown = assertThrows<InvalidPluginException> { PluginManifestReader.read(pluginFile) }

        // Assert
        assertThat(thrown.message).contains("dataVersion")
    }

    @Test
    fun `should refuse a lens schema that is no valid JSON Schema`() {
        // Arrange
        val manifest = """{"id":"tags","name":"Tags","version":"1.0.0","apiVersion":1,"lens":{"dataVersion":1,"nodeSchema":{"type":5}}}"""

        // Act
        val thrown = assertThrows<InvalidPluginException> { PluginManifestReader.read(writePluginPackage(directory, manifest)) }

        // Assert
        assertThat(thrown.message).contains("nodeSchema")
    }

    @Test
    fun `should refuse a lens schema that refers to a schema outside the manifest`() {
        // Arrange
        val manifest =
            """{"id":"tags","name":"Tags","version":"1.0.0","apiVersion":1,""" +
                """"lens":{"dataVersion":1,"dataSchema":{"${'$'}ref":"https://example.org/schema.json"}}}"""

        // Act
        val thrown = assertThrows<InvalidPluginException> { PluginManifestReader.read(writePluginPackage(directory, manifest)) }

        // Assert
        assertThat(thrown.message).contains("dataSchema").contains("https://example.org/schema.json")
    }
}
