package de.maibornwolff.treesitter.excavationsite.languages.dart

import de.maibornwolff.treesitter.excavationsite.shared.domain.CalculationConfig
import de.maibornwolff.treesitter.excavationsite.shared.domain.Extract
import de.maibornwolff.treesitter.excavationsite.shared.domain.IgnoreRule
import de.maibornwolff.treesitter.excavationsite.shared.domain.LanguageDefinition
import de.maibornwolff.treesitter.excavationsite.shared.domain.LeafNodeRule
import de.maibornwolff.treesitter.excavationsite.shared.domain.Metric

object DartDefinition : LanguageDefinition {
    private const val STRING_LITERAL = "string_literal"
    private val COMMENT_MARKERS = setOf("//", "///")

    override val nodeMetrics: Map<String, Set<Metric>> = DartMetricMapping.nodeMetrics
    override val nodeExtractions: Map<String, Extract> = DartExtractionMapping.nodeExtractions

    override val calculationConfig = CalculationConfig(
        ignoreForComplexity = DartMetricMapping.signaturesOfMembers,
        ignoreForRloc = listOf(IgnoreRule.TypeInSet(COMMENT_MARKERS)),
        countAsLeafNode = LeafNodeRule.OfType(STRING_LITERAL)
    )
}
