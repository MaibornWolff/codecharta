package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.CommentParser
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

internal object DartComments {
    private val ANALYZER_DIRECTIVE = Regex("""^//\s*ignore(_for_file)?:""")

    /** The text of a comment without its markers; null for an analyzer directive, which holds no prose. */
    fun proseOf(comment: SyntaxNode): String? =
        if (ANALYZER_DIRECTIVE.containsMatchIn(comment.text)) null else CommentParser.stripCommentMarkers(comment.text)
}
