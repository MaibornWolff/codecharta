package de.maibornwolff.codecharta.model

import com.google.gson.JsonParser
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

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
    fun `should drop the entry of a node that the restructuring took away`() {
        // Arrange
        val lens = PluginLens(1, mapOf(fileId to entry), data)

        // Act
        val rekeyed = lens.rekeyed(tree, Node("root", NodeType.Folder)) { null }

        // Assert
        assertThat(rekeyed).isEqualTo(PluginLens(1, emptyMap(), data))
    }
}
