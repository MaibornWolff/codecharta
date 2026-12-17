package de.maibornwolff.codecharta.serialization

import com.google.gson.JsonParser
import de.maibornwolff.codecharta.model.LensSet
import de.maibornwolff.codecharta.model.Node
import de.maibornwolff.codecharta.model.NodeId
import de.maibornwolff.codecharta.model.NodeType
import de.maibornwolff.codecharta.model.PluginLens
import de.maibornwolff.codecharta.model.Project
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PluginLensSerializationTest {
    private val appId = NodeId.fromSegments(listOf("App.kt"), NodeType.File)

    private fun projectWith(pluginLenses: Map<String, PluginLens>): Project = Project(
        "p",
        listOf(Node("root", NodeType.Folder, children = setOf(Node("App.kt", NodeType.File)))),
        Project.API_VERSION,
        LensSet(pluginLenses = pluginLenses)
    )

    private fun documentWithLens(lensKey: String, lens: String): String {
        val document = JsonParser.parseString(ProjectSerializer.serializeToString(projectWith(emptyMap()))).asJsonObject
        document.getAsJsonObject("lenses").add(lensKey, JsonParser.parseString(lens))
        return document.toString()
    }

    @Test
    fun `should read a plugin lens as a typed lens rather than an opaque one`() {
        // Arrange
        val document = documentWithLens("plugin:report", """{"dataVersion":2,"nodes":{"$appId":{"isTest":true}},"data":{"commits":[]}}""")

        // Act
        val project = ProjectDeserializer.deserializeProject(document)

        // Assert
        val lens = project.lenses.pluginLenses["report"]!!
        assertThat(lens.dataVersion).isEqualTo(2)
        assertThat(lens.nodes).containsEntry(appId, JsonParser.parseString("""{"isTest":true}"""))
        assertThat(lens.data).isEqualTo(JsonParser.parseString("""{"commits":[]}"""))
        assertThat(project.lenses.opaqueLenses).isEmpty()
        assertThat(project.lenses.dataBearingOpaqueLensNames).isEmpty()
    }

    @Test
    fun `should write a plugin lens back exactly as it was read`() {
        // Arrange: numbers whose spelling a round trip through a double would change.
        val lens = """{"dataVersion":1,"nodes":{"$appId":{"share":1.50,"count":3}},"data":{"big":12345678901234567890}}"""
        val written = ProjectSerializer.serializeToString(ProjectDeserializer.deserializeProject(documentWithLens("plugin:report", lens)))

        // Act
        val rewritten = ProjectSerializer.serializeToString(ProjectDeserializer.deserializeProject(written))

        // Assert
        assertThat(written).contains(""""plugin:report":$lens""")
        assertThat(rewritten).isEqualTo(written)
    }

    @Test
    fun `should omit the parts a plugin lens does not carry`() {
        // Arrange
        val project = projectWith(mapOf("report" to PluginLens(1)))

        // Act
        val written = ProjectSerializer.serializeToString(project)

        // Assert
        assertThat(written).contains(""""plugin:report":{"dataVersion":1}""")
    }

    @Test
    fun `should drop a plugin lens entry whose id resolves to no node`() {
        // Arrange
        val document = documentWithLens("plugin:report", """{"dataVersion":1,"nodes":{"ghost-id":{},"$appId":{}}}""")

        // Act
        val project = ProjectDeserializer.deserializeProject(document)

        // Assert
        assertThat(project.lenses.pluginLenses["report"]!!.nodes.keys).containsExactly(appId)
    }

    @Test
    fun `should read data that is null as a lens without data`() {
        // Arrange
        val document = documentWithLens("plugin:report", """{"dataVersion":1,"data":null}""")

        // Act
        val project = ProjectDeserializer.deserializeProject(document)

        // Assert
        assertThat(project.lenses.pluginLenses["report"]!!.data).isNull()
    }

    @Test
    fun `should refuse a plugin lens without a data version and name the lens`() {
        // Arrange
        val document = documentWithLens("plugin:report", """{"nodes":{}}""")

        // Act
        val thrown = assertThrows<IllegalArgumentException> { ProjectDeserializer.deserializeProject(document) }

        // Assert
        assertThat(thrown.message).contains("plugin:report").contains("dataVersion")
    }
}
