package de.maibornwolff.treesitter.excavationsite.languages.javascript.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.TreeTraversal

private const val REST_PATTERN = "rest_pattern"
private const val OBJECT_ASSIGNMENT_PATTERN = "object_assignment_pattern"
private const val ASSIGNMENT_PATTERN = "assignment_pattern"

private val BINDING_PARTS_OF_PAIR = setOf(IDENTIFIER, OBJECT_PATTERN, ARRAY_PATTERN)

/**
 * Recursively extracts identifiers from destructuring patterns.
 */
internal fun extractIdentifiersFromPattern(node: SyntaxNode): List<String> = when (node.type) {
    SHORTHAND_PROPERTY_IDENTIFIER_PATTERN,
    IDENTIFIER -> listOf(node.text)
    REST_PATTERN -> listOfNotNull(TreeTraversal.findFirstChildTextByType(node, IDENTIFIER))
    else -> bindingPartsOf(node).flatMap { extractIdentifiersFromPattern(it) }.toList()
}

// The default value of an assignment pattern follows its target and binds nothing
private fun bindingPartsOf(node: SyntaxNode): Sequence<SyntaxNode> = when (node.type) {
    PAIR_PATTERN -> node.children().filter { it.type in BINDING_PARTS_OF_PAIR }
    OBJECT_ASSIGNMENT_PATTERN,
    ASSIGNMENT_PATTERN -> node.children().take(1)
    else -> node.children()
}
