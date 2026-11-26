package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.languages.dart.firstIdentifier
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDirective
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDirectiveKind
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/** The directives at the top of a Dart file: `library`, `import`, `export`, `part` and `part of`. */
internal object DartDirectives {
    val TYPES = setOf("library_name", "import_or_export", "part_directive", "part_of_directive")

    private const val IDENTIFIER = "identifier"
    private const val URI = "uri"
    private const val CONFIGURABLE_URI = "configurable_uri"
    private const val CONFIGURATION_URI = "configuration_uri"
    private const val STRING_LITERAL = "string_literal"
    private const val DOTTED_NAME = "dotted_identifier_list"
    private const val COMBINATOR = "combinator"
    private const val SHOW = "show"

    fun read(directive: SyntaxNode): DartDirective? = when (directive.type) {
        "library_name" -> DartDirective(DartDirectiveKind.LIBRARY, libraryName = dottedNameOf(directive))
        "part_directive" -> DartDirective(DartDirectiveKind.PART, uris = urisOf(directive))
        "part_of_directive" -> DartDirective(DartDirectiveKind.PART_OF, uris = urisOf(directive), libraryName = dottedNameOf(directive))
        else -> directive.namedChildren().firstOrNull()?.let { importOrExport(it) }
    }

    private fun importOrExport(directive: SyntaxNode): DartDirective? = when (directive.type) {
        "library_import" -> directive.namedChildren().firstOrNull()?.let { specification ->
            withCombinators(DartDirective(DartDirectiveKind.IMPORT, urisOf(specification), prefixOf(specification)), specification)
        }
        "library_export" -> withCombinators(DartDirective(DartDirectiveKind.EXPORT, urisOf(directive)), directive)
        else -> null
    }

    private fun prefixOf(specification: SyntaxNode): String? = specification.firstIdentifier()?.text

    private fun withCombinators(directive: DartDirective, node: SyntaxNode): DartDirective {
        val combinators = node.children().filter { it.type == COMBINATOR }.toList()
        val (shows, hides) = combinators.partition { it.getChild(0).type == SHOW }
        return directive.copy(
            shown = shows.takeIf { it.isNotEmpty() }?.flatMap { namesOf(it) }?.toSet(),
            hidden = hides.flatMap { namesOf(it) }.toSet()
        )
    }

    private fun namesOf(combinator: SyntaxNode): List<String> =
        combinator.children().filter { it.type == IDENTIFIER }.map { it.text }.toList()

    private fun urisOf(node: SyntaxNode): List<String> = node
        .children()
        .flatMap { child ->
            when (child.type) {
                URI -> listOfNotNull(uriText(child))
                CONFIGURABLE_URI -> configurableUris(child)
                else -> emptyList()
            }
        }.toList()

    private fun configurableUris(node: SyntaxNode): List<String> = node
        .children()
        .flatMap { child ->
            when (child.type) {
                URI -> listOfNotNull(uriText(child))
                CONFIGURATION_URI -> child.children().filter { it.type == URI }.mapNotNull { uriText(it) }.toList()
                else -> emptyList()
            }
        }.toList()

    private fun uriText(uri: SyntaxNode): String? =
        uri.children().firstOrNull { it.type == STRING_LITERAL }?.let { DartStrings.contentOf(it.text) }

    private fun dottedNameOf(node: SyntaxNode): String? = node.children().firstOrNull { it.type == DOTTED_NAME }?.let { name ->
        name.children().filter { it.type == IDENTIFIER }.joinToString(".") { it.text }
    }
}
