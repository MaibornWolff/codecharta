package de.maibornwolff.treesitter.excavationsite.languages.kotlin.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/** The classes and objects of a Kotlin file, the misparsed ones included: their names and how they nest. */
internal object ClassDeclarations {
    const val OBJECT_DECLARATION = "object_declaration"
    private const val CLASS_DECLARATION = "class_declaration"
    private const val TYPE_IDENTIFIER = "type_identifier"

    val NODE_TYPES = setOf(CLASS_DECLARATION, OBJECT_DECLARATION)

    fun isClassDeclaration(node: SyntaxNode): Boolean = node.type in NODE_TYPES || MisparsedClasses.isMisparsedClass(node)

    fun nameOf(node: SyntaxNode): String = if (MisparsedClasses.isMisparsedClass(node)) {
        MisparsedClasses.nameOf(node)
    } else {
        typeIdentifierOf(node)
    }

    /** The names of the classes around [node], outermost first; [namesByStartByte] holds names already read. */
    fun parentPath(node: SyntaxNode, namesByStartByte: Map<Int, String>): List<String> {
        val parents = mutableListOf<String>()
        var current = node.parent
        while (!current.isNull) {
            if (isClassDeclaration(current)) {
                val parentName = namesByStartByte[current.startByte] ?: nameOf(current)
                if (parentName.isNotBlank()) {
                    parents.add(0, parentName)
                }
            }
            current = current.parent
        }
        return parents
    }

    private fun typeIdentifierOf(node: SyntaxNode): String = node
        .children()
        .firstOrNull { it.type == TYPE_IDENTIFIER }
        ?.text
        ?.trim()
        ?: ""
}
