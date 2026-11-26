package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.languages.dart.DartNodeTypes
import de.maibornwolff.treesitter.excavationsite.languages.dart.firstIdentifier
import de.maibornwolff.treesitter.excavationsite.languages.dart.variableName
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/** The members of the body of a class, mixin, enum, extension or extension type. */
internal object DartMembers {
    val BODIES = setOf("class_body", "extension_body", "enum_body")

    private const val IDENTIFIER = "identifier"
    private const val METHOD_SIGNATURE = "method_signature"
    private const val FUNCTION_BODY = "function_body"

    /** The members of [body], each as its nodes: a method is its signature and the body beside it. */
    fun of(body: SyntaxNode): List<List<SyntaxNode>> {
        val members = mutableListOf<MutableList<SyntaxNode>>()
        body.children().forEach { child ->
            val method = members.lastOrNull()
            if (child.type == FUNCTION_BODY &&
                method?.singleOrNull()?.type == METHOD_SIGNATURE
            ) {
                method.add(child)
            } else {
                members.add(mutableListOf(child))
            }
        }
        return members
    }

    /** The names the members of [body] declare: its fields, methods, getters, setters and enum values. */
    fun namesOf(body: SyntaxNode): Set<String> = body
        .children()
        .flatMap { member ->
            member.children().flatMap { part ->
                when (part.type) {
                    in DartNodeTypes.SIGNATURES -> listOfNotNull(part.firstIdentifier()?.text)
                    in DartNodeTypes.VARIABLE_LISTS -> part.children().mapNotNull { it.variableName() }.toList()
                    IDENTIFIER -> listOf(part.text).takeIf { member.type == "enum_constant" }.orEmpty()
                    else -> emptyList()
                }
            }
        }.toSet()
}
