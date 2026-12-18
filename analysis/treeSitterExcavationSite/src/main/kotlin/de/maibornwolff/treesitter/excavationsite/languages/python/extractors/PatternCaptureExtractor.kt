package de.maibornwolff.treesitter.excavationsite.languages.python.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.TreeTraversal
import de.maibornwolff.treesitter.excavationsite.shared.domain.orNull

/**
 * Extracts pattern capture variables from case_clause.
 * Recursively finds all captured identifiers in pattern matching.
 */
internal fun extractPatternCaptureVariables(node: SyntaxNode, findFirstIdentifier: (SyntaxNode) -> String?): List<String> {
    val patternNode = node.getChildByFieldName("pattern")

    return if (!patternNode.isNull) {
        extractCapturesFromNode(patternNode, findFirstIdentifier)
    } else {
        node
            .children()
            .takeWhile {
                it.type != ":" && it.type != "block"
            }.filter { it.type != "case" }
            .flatMap { extractCapturesFromNode(it, findFirstIdentifier) }
            .toList()
    }
}

private fun extractCapturesFromNode(node: SyntaxNode, findFirstIdentifier: (SyntaxNode) -> String?): List<String> = when (node.type) {
    "splat_pattern" -> listOfNotNull(findFirstIdentifier(node))
    "identifier" -> {
        val text = node.text
        if (text != "_" && !isClassNameInPattern(node)) {
            listOf(text)
        } else {
            emptyList()
        }
    }
    else -> capturingPartsOf(node).flatMap { extractCapturesFromNode(it, findFirstIdentifier) }.toList()
}

// The key of a keyword pattern names a parameter of the class and captures nothing
private fun capturingPartsOf(node: SyntaxNode): Sequence<SyntaxNode> = when (node.type) {
    "keyword_pattern" -> sequenceOf(node.getChildByFieldName("value")).filterNot { it.isNull }
    else -> node.children()
}

/**
 * Checks if an identifier is the class name in a class_pattern (not a capture).
 * In `case Point(x, y):`, "Point" is the class name, "x" and "y" are captures.
 */
private fun isClassNameInPattern(node: SyntaxNode): Boolean {
    val parent = node.parent
    if (parent.isNull) return false
    return when (parent.type) {
        "class_pattern" -> {
            val classField = parent.getChildByFieldName("class")
            !classField.isNull &&
                (classField == node || TreeTraversal.isDescendantOf(node, classField))
        }
        "dotted_name" -> parent.parent.orNull()?.type == "class_pattern"
        else -> false
    }
}
