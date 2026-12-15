package de.maibornwolff.treesitter.excavationsite.languages.swift.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/** The names a node binds in the scope it opens, as Swift scopes them (`swift.md`, decision 3). */
internal object SwiftBindings {
    private const val SIMPLE_IDENTIFIER = "simple_identifier"
    private const val TYPE_IDENTIFIER = "type_identifier"
    private const val VALUE_BINDING_PATTERN = "value_binding_pattern"
    private const val PATTERN = "pattern"
    private const val DOT = "."
    private val FUNCTIONS = setOf(
        "function_declaration",
        "init_declaration",
        "deinit_declaration",
        "subscript_declaration",
        "macro_declaration",
        "protocol_function_declaration"
    )
    private val TYPES = setOf("class_declaration", "protocol_declaration", "typealias_declaration")
    private val ACCESSORS = setOf("computed_setter", "willset_clause", "didset_clause")
    private val IMPLICIT_ACCESSOR_NAMES = setOf("newValue", "oldValue")
    private const val IMPLICIT_ERROR_NAME = "error"
    private val PARAMETERS = setOf("parameter", "lambda_parameter", "capture_list_item")
    private val CONDITIONALS = setOf("if_statement", "while_statement", "guard_statement")
    private val BRANCHES = setOf("for_statement", "switch_entry")

    val SCOPES = FUNCTIONS + TYPES + ACCESSORS + BRANCHES + setOf("lambda_literal", "statements", "catch_block")

    fun ownScopeOf(node: SyntaxNode): Set<String> = when (node.type) {
        in FUNCTIONS -> functionScopeOf(node)
        in TYPES -> typeParametersOf(node)
        in ACCESSORS -> IMPLICIT_ACCESSOR_NAMES + node.children().filter { it.type == SIMPLE_IDENTIFIER }.map { it.text }
        "lambda_literal" -> parametersBelow(node)
        "statements" -> node.children().flatMapTo(HashSet()) { declaredBy(it) }
        "catch_block" -> patternNamesOf(node) + IMPLICIT_ERROR_NAME
        in BRANCHES, in CONDITIONALS -> conditionNamesOf(node) + patternNamesOf(node)
        else -> emptySet()
    }

    // The names a statement of a block declares for the whole block
    private fun declaredBy(statement: SyntaxNode): Set<String> = when (statement.type) {
        "property_declaration" -> patternNamesOf(statement)
        "function_declaration" -> setOfNotNull(firstOfType(statement, SIMPLE_IDENTIFIER))
        in TYPES -> setOfNotNull(firstOfType(statement, TYPE_IDENTIFIER))
        "guard_statement" -> conditionNamesOf(statement) + patternNamesOf(statement)
        else -> emptySet()
    }

    private fun functionScopeOf(function: SyntaxNode): Set<String> =
        setOfNotNull(firstOfType(function, SIMPLE_IDENTIFIER)) + parametersBelow(function) + typeParametersOf(function)

    private fun typeParametersOf(declaration: SyntaxNode): Set<String> = declaration
        .children()
        .filter { it.type == "type_parameters" }
        .flatMap { it.children() }
        .mapNotNull { parameter -> firstOfType(parameter, TYPE_IDENTIFIER) }
        .toSet()

    // The names of the parameters of a function or closure, its own nested functions and closures left out
    private fun parametersBelow(node: SyntaxNode): Set<String> = node
        .children()
        .filter { it.type !in SCOPES }
        .flatMap { child ->
            if (child.type in
                PARAMETERS
            ) {
                child.children().filter { it.type == SIMPLE_IDENTIFIER }.map { it.text }
            } else {
                parametersBelow(child).asSequence()
            }
        }.toSet()

    // `if let bonus = value`, `guard let speed`: the name right after `let` or `var`
    private fun conditionNamesOf(node: SyntaxNode): Set<String> = node
        .children()
        .zipWithNext()
        .filter { (first, second) -> first.type == VALUE_BINDING_PATTERN && second.type == SIMPLE_IDENTIFIER }
        .map { (_, name) -> name.text }
        .toSet()

    // The names a pattern binds; a name after a dot is an enum case it matches
    private fun patternNamesOf(node: SyntaxNode): Set<String> = node
        .children()
        .filter { it.type == PATTERN || it.type == "switch_pattern" }
        .flatMap { namesInPattern(it) }
        .toSet()

    private fun namesInPattern(pattern: SyntaxNode): Sequence<String> {
        val children = pattern.children().toList()
        return children.asSequence().flatMapIndexed { index, child ->
            when {
                child.type == SIMPLE_IDENTIFIER && children.getOrNull(index - 1)?.type != DOT -> sequenceOf(child.text)
                child.type == PATTERN -> namesInPattern(child)
                else -> emptySequence()
            }
        }
    }

    private fun firstOfType(node: SyntaxNode, type: String): String? = node.children().firstOrNull { it.type == type }?.text
}
