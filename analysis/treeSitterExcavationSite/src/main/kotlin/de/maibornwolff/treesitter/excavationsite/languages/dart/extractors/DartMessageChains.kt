package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.orNull

/** A message chain is a run of selectors side by side that makes at least [CALLS_OF_A_CHAIN] calls. */
internal object DartMessageChains {
    private const val SELECTOR = "selector"
    private const val ARGUMENT_PART = "argument_part"
    private const val CALLS_OF_A_CHAIN = 4

    /** True for the call that makes its run of selectors a chain, so that every chain counts once. */
    fun completesChain(selector: SyntaxNode): Boolean {
        if (!isCall(selector)) return false
        val callsBefore = generateSequence(selector.prevSibling.orNull()) { it.prevSibling.orNull() }
            .takeWhile { it.type == SELECTOR }
            .count(::isCall)
        return callsBefore == CALLS_OF_A_CHAIN - 1
    }

    private fun isCall(selector: SyntaxNode): Boolean = selector.children().any { it.type == ARGUMENT_PART }
}
