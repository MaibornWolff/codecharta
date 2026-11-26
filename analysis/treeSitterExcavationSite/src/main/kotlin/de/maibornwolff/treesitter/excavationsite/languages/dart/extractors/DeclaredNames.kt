package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.languages.dart.firstIdentifier
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

private const val IDENTIFIER = "identifier"
private const val TYPE_IDENTIFIER = "type_identifier"
private const val IN_KEYWORD = "in"
private const val ASSIGNMENT = "="
private const val FORMAL_PARAMETERS = "formal_parameter_list"
private const val TYPE_PARAMETERS = "type_parameters"
private val DECLARING_PATTERNS = setOf("constant_pattern", "variable_pattern")

/** The name after the dot of a named constructor; an unnamed one repeats the class name and declares none. */
internal fun extractConstructorName(signature: SyntaxNode): String? = signature
    .children()
    .filter { it.type == IDENTIFIER }
    .drop(1)
    .firstOrNull()
    ?.text

/** The variables of a `for (final x in xs)` loop; the classic loop declares its variable in a declaration of its own. */
internal fun extractLoopVariables(loopParts: SyntaxNode): List<String> = loopVariablesOf(loopParts).map { it.text }

internal fun extractPatternVariables(declaration: SyntaxNode): List<String> = patternVariablesOf(declaration).map { it.text }

/** The field an extension type wraps, after the type it writes and the name of a named constructor. */
internal fun extractRepresentationField(representation: SyntaxNode): String? =
    representation.children().lastOrNull { it.type == IDENTIFIER }?.text

internal fun extractTypeAliasName(typeAlias: SyntaxNode): String? = typeAliasNameOf(typeAlias)?.text

/** The variable of `for (final x in xs)` or the variables of its pattern, as in `for (final (k, v) in entries)`. */
internal fun loopVariablesOf(loopParts: SyntaxNode): List<SyntaxNode> {
    val children = loopParts.children().toList()
    val beforeIn = children.indexOfFirst { it.type == IN_KEYWORD }
    if (beforeIn < 0) return emptyList()
    val declaring = children.take(beforeIn)
    return declaring.lastOrNull { it.type == IDENTIFIER }?.let { listOf(it) } ?: declaring.flatMap { variablesInPattern(it) }
}

/** The variables of `var (a, b) = …` or `final Point(:x) = …`, which declare every name their pattern holds. */
internal fun patternVariablesOf(declaration: SyntaxNode): List<SyntaxNode> =
    declaration.children().takeWhile { it.type != ASSIGNMENT }.flatMap { variablesInPattern(it) }.toList()

// In a declaring pattern a name stands for a variable, not for the constant it would match elsewhere
private fun variablesInPattern(pattern: SyntaxNode): List<SyntaxNode> = when (pattern.type) {
    in DECLARING_PATTERNS -> listOfNotNull(pattern.firstIdentifier())
    else -> pattern.children().flatMap { variablesInPattern(it) }.toList()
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
