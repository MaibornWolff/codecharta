package de.maibornwolff.treesitter.excavationsite.languages.dart

import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.DartMessageChains
import de.maibornwolff.treesitter.excavationsite.shared.domain.AvailableFileMetrics
import de.maibornwolff.treesitter.excavationsite.shared.domain.IgnoreRule
import de.maibornwolff.treesitter.excavationsite.shared.domain.Metric
import de.maibornwolff.treesitter.excavationsite.shared.domain.MetricCondition
import de.maibornwolff.treesitter.excavationsite.shared.domain.MetricMapping
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

object DartMetricMapping : MetricMapping {
    private const val FUNCTION_BODY = "function_body"
    private const val METHOD_SIGNATURE = "method_signature"
    private const val DECLARATION = "declaration"
    private val SIGNATURES = listOf("function_signature", "getter_signature", "setter_signature")
    private const val TRY_STATEMENT = "try_statement"
    private const val TRY_KEYWORD = "try"
    private const val EXPRESSION_BODY_MARKER = "=>"
    private val FREE_FUNCTION_PARENTS = setOf("program", "lambda_expression")
    private val NO_WILDCARD_CASE = Regex("(?s)(?!_\\s*=>).*")

    override val nodeMetrics: Map<String, Set<Metric>> = buildMap {
        listOf(
            "if_statement",
            "if_element",
            "for_statement",
            "for_element",
            "while_statement",
            "do_statement",
            "switch_statement_case",
            "conditional_expression",
            "logical_and_operator",
            "logical_or_operator",
            "??",
            "??=",
            "when"
        ).forEach { put(it, setOf(Metric.LogicComplexity)) }
        put("switch_expression_case", setOf(Metric.LogicComplexityConditional(MetricCondition.TextMatches(NO_WILDCARD_CASE))))
        put("block", setOf(Metric.LogicComplexityConditional(MetricCondition.Holds(::isCatchHandler)), functionBlock()))

        put(METHOD_SIGNATURE, setOf(Metric.FunctionComplexity, Metric.Function))
        SIGNATURES.forEach { signature ->
            val isFreeFunction = MetricCondition.ParentMatches(FREE_FUNCTION_PARENTS)
            put(signature, setOf(Metric.FunctionComplexity, Metric.FunctionConditional(isFreeFunction)))
        }
        put("function_expression", setOf(Metric.FunctionComplexity))

        put(
            FUNCTION_BODY,
            setOf(
                Metric.FunctionBodyBesideSignature,
                Metric.FunctionBodyConditional(MetricCondition.AnyChildMatches(setOf(EXPRESSION_BODY_MARKER)))
            )
        )

        put("formal_parameter", setOf(Metric.Parameter))

        listOf("comment", "documentation_comment").forEach { put(it, setOf(Metric.CommentLine)) }

        // The grammar lists the selectors of a chain side by side instead of nesting them, which MessageChain expects
        put(
            "selector",
            setOf(Metric.Counted(AvailableFileMetrics.MESSAGE_CHAINS, MetricCondition.Holds(DartMessageChains::completesChain)))
        )
    }

    /** A member's signature counts through the method signature around it, and a declaration without a body not at all. */
    val signaturesOfMembers: List<IgnoreRule> = SIGNATURES.flatMap { signature ->
        listOf(IgnoreRule.TypeWithParentType(signature, METHOD_SIGNATURE), IgnoreRule.TypeWithParentType(signature, DECLARATION))
    }

    private fun functionBlock(): Metric = Metric.FunctionBodyConditional(MetricCondition.ParentMatches(setOf(FUNCTION_BODY)))

    private fun isCatchHandler(block: SyntaxNode): Boolean = block.parent.type == TRY_STATEMENT && block.prevSibling.type != TRY_KEYWORD
}
