package de.maibornwolff.codecharta.model

class Node(
    val name: String,
    val type: NodeType? = NodeType.File,
    val attributes: Map<String, Any> = mapOf(),
    val link: String? = "",
    override val children: Set<Node> = setOf(),
    val checksum: String? = null
) : Tree<Node>() {
    override fun getPathOfChild(child: Tree<Node>): Path {
        if (!children.contains(child)) {
            throw NoSuchElementException("Child $child not contained in MutableNode.")
        }
        return Path(listOf((child.asTreeNode()).name))
    }

    override fun toString(): String = "Node(name='$name', type=$type, attributes=$attributes, link=$link, children=$children)"
}
