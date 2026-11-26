package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.languages.dart.firstIdentifier
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

private const val IDENTIFIER = "identifier"
private const val TYPE_IDENTIFIER = "type_identifier"
private const val IN_KEYWORD = "in"
private const val ASSIGNMENT = "="
private const val FORMAL_PARAMETERS = "formal_parameter_list"
private const val TYPE_PARAMETERS = "type_parameters"

/** The name after the dot of a named constructor; an unnamed one repeats the class name and declares none. */
internal fun extractConstructorName(signature: SyntaxNode): String? = signature
    .children()
    .filter { it.type == IDENTIFIER }
    .drop(1)
    .firstOrNull()
    ?.text

/** The variable of a `for (final x in xs)` loop; the classic loop declares its variable in a declaration of its own. */
internal fun extractLoopVariable(loopParts: SyntaxNode): String? = loopVariableOf(loopParts)?.text

/** The field an extension type wraps, after the type it writes and the name of a named constructor. */
internal fun extractRepresentationField(representation: SyntaxNode): String? =
    representation.children().lastOrNull { it.type == IDENTIFIER }?.text

internal fun extractTypeAliasName(typeAlias: SyntaxNode): String? = typeAliasNameOf(typeAlias)?.text

internal fun loopVariableOf(loopParts: SyntaxNode): SyntaxNode? {
    if (loopParts.children().none { it.type == IN_KEYWORD }) return null
    return loopParts.firstIdentifier()
}

/**
 * The name of `typedef Name = Type;`, or of the older `typedef Result Name(Parameters);`, whose name stands right
 * before its type or formal parameters.
 */
internal fun typeAliasNameOf(typeAlias: SyntaxNode): SyntaxNode? {
    val children = typeAlias.children().toList()
    val end = children.indexOfFirst { it.type == ASSIGNMENT || it.type == FORMAL_PARAMETERS || it.type == TYPE_PARAMETERS }
    return children.take(if (end < 0) children.size else end).lastOrNull { it.type == TYPE_IDENTIFIER }
}
