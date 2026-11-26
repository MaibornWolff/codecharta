package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/** The children of a node that are names it binds: of a declaration, a parameter, a variable, a loop or a pattern. */
internal object DartBindings {
    private const val IDENTIFIER = "identifier"
    private const val TYPE_IDENTIFIER = "type_identifier"
    private const val ASSIGNMENT = "="
    private val FIRST_IDENTIFIER = setOf(
        "class_definition",
        "extension_type_declaration",
        "mixin_declaration",
        "extension_declaration",
        "enum_declaration",
        "enum_constant",
        "function_signature",
        "getter_signature",
        "setter_signature",
        "initialized_identifier",
        "static_final_declaration",
        "variable_pattern"
    )
    private val EVERY_IDENTIFIER = setOf(
        "constructor_signature",
        "constant_constructor_signature",
        "factory_constructor_signature",
        "redirecting_factory_constructor_signature",
        "formal_parameter",
        "typed_identifier",
        "representation_declaration",
        "catch_parameters"
    )

    fun namesBoundBy(node: SyntaxNode): List<SyntaxNode> = when (node.type) {
        in FIRST_IDENTIFIER -> listOfNotNull(node.children().firstOrNull { it.type == IDENTIFIER })
        in EVERY_IDENTIFIER -> node.children().filter { it.type == IDENTIFIER }.toList()
        "initialized_variable_definition" -> node.children().takeWhile { it.type != ASSIGNMENT }.filter { it.type == IDENTIFIER }.toList()
        "type_parameter" -> listOfNotNull(node.children().firstOrNull { it.type == TYPE_IDENTIFIER })
        "type_alias" -> listOfNotNull(typeAliasNameOf(node))
        "for_loop_parts" -> listOfNotNull(loopVariableOf(node))
        else -> emptyList()
    }
}
