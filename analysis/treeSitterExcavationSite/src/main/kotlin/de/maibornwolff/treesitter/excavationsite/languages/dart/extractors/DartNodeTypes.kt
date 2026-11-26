package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/** The node types of the Dart grammar that the metrics, the text extraction and the dependency facts all read. */
internal object DartNodeTypes {
    const val IDENTIFIER = "identifier"
    val COMMENTS = setOf("comment", "documentation_comment")
    val SIGNATURES = setOf("function_signature", "getter_signature", "setter_signature")
    val VARIABLE_LISTS = setOf("static_final_declaration_list", "initialized_identifier_list", "identifier_list")
    val CONSTRUCTOR_SIGNATURES = setOf(
        "constructor_signature",
        "constant_constructor_signature",
        "factory_constructor_signature",
        "redirecting_factory_constructor_signature"
    )
}

internal fun SyntaxNode.firstIdentifier(): SyntaxNode? = children().firstOrNull { it.type == DartNodeTypes.IDENTIFIER }

/** The name a variable of a variable list declares: an `external` declaration lists bare identifiers. */
internal fun SyntaxNode.variableName(): String? = if (type == DartNodeTypes.IDENTIFIER) text else firstIdentifier()?.text
