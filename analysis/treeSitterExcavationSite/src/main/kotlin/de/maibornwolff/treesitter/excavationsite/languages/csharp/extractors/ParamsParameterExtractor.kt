package de.maibornwolff.treesitter.excavationsite.languages.csharp.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

private const val IDENTIFIER = "identifier"
private const val PARAMS = "params"
private const val ARRAY_TYPE = "array_type"

/**
 * Extracts params parameters in order: `void Method(params int[] numbers)`
 *
 * Finds identifiers that follow the pattern: params -> array_type -> identifier
 */
internal fun extractParamsParametersInOrder(node: SyntaxNode): List<String> {
    data class State(val foundParams: Boolean, val foundArrayType: Boolean, val names: List<String>)

    return node
        .children()
        .fold(State(false, false, emptyList())) { state, child ->
            when (child.type) {
                PARAMS -> state.copy(foundParams = true, foundArrayType = false)
                ARRAY_TYPE ->
                    if (state.foundParams) state.copy(foundArrayType = true) else state
                IDENTIFIER ->
                    if (state.foundParams && state.foundArrayType) {
                        State(false, false, state.names + child.text)
                    } else {
                        state
                    }
                else -> state
            }
        }.names
}
