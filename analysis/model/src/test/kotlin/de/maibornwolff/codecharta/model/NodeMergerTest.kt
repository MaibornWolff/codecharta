package de.maibornwolff.codecharta.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class NodeMergerTest {
    @Test
    fun `NodeMaxAttributeMerger should merge node with the same name`() {
        val name = "Name"
        val type = NodeType.File
        val link = "node1"
        val attrib1 = mapOf("attrib11" to 1.0)
        val node1 = MutableNode(name, type, attrib1, link)
        val node2 = MutableNode(name, type)

        val newNode = NodeMaxAttributeMerger.merge(node1, listOf(node2))

        assertThat(newNode.name).isEqualTo(name)
        assertThat(newNode.type).isEqualTo(type)
        assertThat(newNode.link).isEqualTo(link)
        assertThat(newNode.attributes).hasSize(1)
        assertThat(newNode.attributes["attrib11"]).isEqualTo(1.0 as Any)
    }

    @Test
    fun `NodeMaxAttributeMerger should keep the content hash when the merged nodes agree`() {
        // Arrange: two nodes for the same file, one with a checksum and one without.
        val node1 = MutableNode("App.kt", NodeType.File, checksum = "hash-1")
        val node2 = MutableNode("App.kt", NodeType.File)

        // Act
        val merged = NodeMaxAttributeMerger.merge(node1, listOf(node2))

        // Assert: the content hash survives the merge (so the result stays --base-file usable).
        assertThat(merged.checksum).isEqualTo("hash-1")
    }

    @Test
    fun `NodeMaxAttributeMerger should drop the content hash on a genuine conflict`() {
        // Arrange: two nodes for the same file with differing checksums.
        val node1 = MutableNode("App.kt", NodeType.File, checksum = "hash-1")
        val node2 = MutableNode("App.kt", NodeType.File, checksum = "hash-2")

        // Act
        val merged = NodeMaxAttributeMerger.merge(node1, listOf(node2))

        // Assert: conflicting content cannot claim a single hash.
        assertThat(merged.checksum).isNull()
    }

    @Test
    fun `NodeMaxAttributeMerger should NOT merge children when children present`() {
        val child1 = MutableNode("child1", NodeType.File)
        val child2 = MutableNode("child2", NodeType.Folder)
        val child1Modified = MutableNode("child1", NodeType.File, mapOf(Pair("someAttribute", 1.0f)), "", setOf())
        val node1 =
            MutableNode(
                "Name",
                NodeType.File,
                mapOf(),
                "",
                setOf(child1Modified)
            )
        val node2 = MutableNode("Name", NodeType.File, mapOf(), "", setOf(child1, child2))

        val newNode = NodeMaxAttributeMerger.merge(node1, listOf(node2))

        assertThat(newNode.children).hasSize(0)
    }

    @Test
    fun `NodeMaxAttributeMerger should keep the children of all nodes when the first node keeps children on merge`() {
        // Arrange
        val folder = MutableNode("src", NodeType.Folder, childrenList = setOf(MutableNode("a.kt")), keepsChildrenOnMerge = true)
        val otherFolder = MutableNode("src", NodeType.Folder, childrenList = setOf(MutableNode("b.kt")))

        // Act
        val merged = NodeMaxAttributeMerger.merge(folder, listOf(otherFolder))

        // Assert
        assertThat(merged.children.map { it.name }).containsExactlyInAnyOrder("a.kt", "b.kt")
        assertThat(merged.keepsChildrenOnMerge).isTrue()
    }
}
