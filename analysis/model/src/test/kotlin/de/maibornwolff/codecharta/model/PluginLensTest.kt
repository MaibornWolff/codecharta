package de.maibornwolff.codecharta.model

import com.google.gson.JsonParser
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PluginLensTest {
    private val fileId = NodeId.fromSegments(listOf("src", "App.kt"), NodeType.File)
    private val tree =
        Node("root", NodeType.Folder, children = setOf(Node("src", NodeType.Folder, children = setOf(Node("App.kt", NodeType.File)))))
    private val entry = JsonParser.parseString("""{"isTest":true}""")
    private val data = JsonParser.parseString("""{"commits":[]}""")

    @Test
    fun `should re-key its entries onto a restructured tree and keep its data`() {
        // Arrange
        val lens = PluginLens(2, mapOf(fileId to entry), data)
        val movedTree = Node("root", NodeType.Folder, children = setOf(Node("alpha", NodeType.Folder, children = tree.children)))

        // Act
        val rekeyed = lens.rekeyed(tree, movedTree) { segments -> if (segments.isEmpty()) segments else listOf("alpha") + segments }

        // Assert
        val movedFileId = NodeId.fromSegments(listOf("alpha", "src", "App.kt"), NodeType.File)
        assertThat(rekeyed).isEqualTo(PluginLens(2, mapOf(movedFileId to entry), data))
    }

    @Test
    fun `should unite the entries of both lenses by node id`() {
        // Arrange
        val otherEntry = JsonParser.parseString("""{"isTest":false}""")
        val first = PluginLens(1, mapOf("backend-id" to entry, "shared-id" to entry))
        val second = PluginLens(1, mapOf("frontend-id" to otherEntry, "shared-id" to entry))

        // Act
        val merged = first.merge(second, "report")

        // Assert
        assertThat(merged.nodes).isEqualTo(mapOf("backend-id" to entry, "shared-id" to entry, "frontend-id" to otherEntry))
    }

    @Test
    fun `should refuse to merge different entries of one node and name the plugin and the node`() {
        // Arrange
        val first = PluginLens(1, mapOf("shared-id" to entry))
        val second = PluginLens(1, mapOf("shared-id" to JsonParser.parseString("""{"isTest":false}""")))

        // Act
        val thrown = assertThrows<LensMergeException> { first.merge(second, "report") }

        // Assert
        assertThat(thrown.message).contains("plugin:report").contains("shared-id")
    }

    @Test
    fun `should keep the data of the only lens that has any`() {
        // Arrange
        val withData = PluginLens(1, data = data)

        // Act
        val mergedFromLeft = withData.merge(PluginLens(1), "report")
        val mergedFromRight = PluginLens(1).merge(withData, "report")

        // Assert
        assertThat(mergedFromLeft.data).isEqualTo(data)
        assertThat(mergedFromRight.data).isEqualTo(data)
    }

    @Test
    fun `should keep data that both lenses carry equally`() {
        // Arrange
        val first = PluginLens(1, data = data)
        val second = PluginLens(1, data = JsonParser.parseString("""{"commits":[]}"""))

        // Act
        val merged = first.merge(second, "report")

        // Assert
        assertThat(merged.data).isEqualTo(data)
    }

    @Test
    fun `should refuse to merge different data and name the plugin`() {
        // Arrange
        val first = PluginLens(1, data = data)
        val second = PluginLens(1, data = JsonParser.parseString("""{"commits":[1]}"""))

        // Act
        val thrown = assertThrows<LensMergeException> { first.merge(second, "report") }

        // Assert
        assertThat(thrown.message).contains("plugin:report").contains("data")
    }

    @Test
    fun `should refuse to merge lenses of different data versions and name both`() {
        // Arrange
        val first = PluginLens(1)
        val second = PluginLens(2)

        // Act
        val thrown = assertThrows<LensMergeException> { first.merge(second, "report") }

        // Assert
        assertThat(thrown.message).contains("plugin:report").contains("1").contains("2")
    }

    @Test
    fun `should keep only the entries of the given nodes`() {
        // Arrange
        val lens = PluginLens(1, mapOf("kept-id" to entry, "gone-id" to entry), data)

        // Act
        val resolved = lens.keepingNodesOf(setOf("kept-id"))

        // Assert
        assertThat(resolved).isEqualTo(PluginLens(1, mapOf("kept-id" to entry), data))
    }

    @Test
    fun `should drop the entry of a node that the restructuring took away`() {
        // Arrange
        val lens = PluginLens(1, mapOf(fileId to entry), data)

        // Act
        val rekeyed = lens.rekeyed(tree, Node("root", NodeType.Folder)) { null }

        // Assert
        assertThat(rekeyed).isEqualTo(PluginLens(1, emptyMap(), data))
    }
}
