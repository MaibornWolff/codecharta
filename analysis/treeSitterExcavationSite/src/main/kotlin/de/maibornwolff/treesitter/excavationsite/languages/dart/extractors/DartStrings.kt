package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/**
 * The text of a string literal, which the grammar does not split into parts: adjacent strings are one literal, and
 * neither the content nor an interpolation's end is a node of its own.
 */
internal object DartStrings {
    private const val URI = "uri"
    private const val RAW_PREFIX = 'r'
    private const val ESCAPE = '\\'
    private const val INTERPOLATION = '$'
    private const val EXPRESSION_START = '{'
    private const val EXPRESSION_END = '}'
    private const val INTERPOLATION_GAP = " "
    private const val ESCAPE_LENGTH = 2
    private const val LINE_COMMENT = "//"
    private const val LINE_END = "\n"
    private const val BLOCK_COMMENT = "/*"
    private const val BLOCK_COMMENT_END = "*/"
    private val TRIPLE_QUOTES = listOf("'''", "\"\"\"")
    private val QUOTES = setOf('\'', '"')

    /** The content of a literal, without the paths of imports, exports and parts, whose words are no domain words. */
    fun contentOutsideDirectives(literal: SyntaxNode): String? = if (literal.parent.type == URI) null else contentOf(literal.text)

    fun isRaw(literal: SyntaxNode): Boolean = literal.text.firstOrNull() == RAW_PREFIX

    fun contentOf(literal: String): String {
        val content = StringBuilder()
        var position = 0
        while (position < literal.length) {
            position = when {
                startsPart(literal, position) -> appendPart(literal, position, content)
                literal.startsWith(LINE_COMMENT, position) -> endOfComment(literal, position + LINE_COMMENT.length, LINE_END)
                literal.startsWith(BLOCK_COMMENT, position) -> endOfComment(literal, position + BLOCK_COMMENT.length, BLOCK_COMMENT_END)
                else -> position + 1
            }
        }
        return content.toString()
    }

    private fun startsPart(literal: String, position: Int): Boolean =
        literal[position] in QUOTES || (literal[position] == RAW_PREFIX && literal.getOrNull(position + 1) in QUOTES)

    // Past the end of a comment between two parts, or the end of the literal
    private fun endOfComment(literal: String, afterOpening: Int, end: String): Int {
        val found = literal.indexOf(end, afterOpening)
        return if (found < 0) literal.length else found + end.length
    }

    private fun appendPart(literal: String, start: Int, content: StringBuilder): Int {
        val isRaw = literal[start] == RAW_PREFIX
        val quoteStart = if (isRaw) start + 1 else start
        val quote = TRIPLE_QUOTES.firstOrNull { literal.startsWith(it, quoteStart) } ?: literal[quoteStart].toString()
        var position = quoteStart + quote.length
        while (position < literal.length && !literal.startsWith(quote, position)) {
            position = when {
                isRaw -> appendCharacter(literal, position, content)
                literal[position] == ESCAPE -> appendEscape(literal, position, content)
                literal[position] == INTERPOLATION -> skipInterpolation(literal, position, content)
                else -> appendCharacter(literal, position, content)
            }
        }
        return position + quote.length
    }

    private fun appendCharacter(literal: String, position: Int, content: StringBuilder): Int {
        content.append(literal[position])
        return position + 1
    }

    private fun appendEscape(literal: String, position: Int, content: StringBuilder): Int {
        val end = minOf(position + ESCAPE_LENGTH, literal.length)
        content.append(literal, position, end)
        return end
    }

    private fun skipInterpolation(literal: String, position: Int, content: StringBuilder): Int {
        content.append(INTERPOLATION_GAP)
        val afterSign = position + 1
        if (afterSign < literal.length && literal[afterSign] == EXPRESSION_START) return endOfExpression(literal, afterSign)
        var end = afterSign
        while (end < literal.length && isIdentifierPart(literal[end])) end++
        return end
    }

    private fun endOfExpression(literal: String, open: Int): Int {
        var depth = 0
        var position = open
        while (position < literal.length) {
            when (literal[position]) {
                EXPRESSION_START -> depth++
                EXPRESSION_END -> if (--depth == 0) return position + 1
            }
            position++
        }
        return position
    }

    private fun isIdentifierPart(character: Char): Boolean = character.isLetterOrDigit() || character == '_'
}
