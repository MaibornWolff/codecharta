package de.maibornwolff.treesitter.excavationsite.languages.dart

import de.maibornwolff.treesitter.excavationsite.languages.dart.extractors.DartMessageChains
import de.maibornwolff.treesitter.excavationsite.shared.domain.AvailableFileMetrics
import de.maibornwolff.treesitter.excavationsite.shared.domain.Metric
import de.maibornwolff.treesitter.excavationsite.shared.domain.MetricCondition
import de.maibornwolff.treesitter.excavationsite.shared.domain.MetricMapping
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.orNull

object DartMetricMapping : MetricMapping {
    private const val FUNCTION_BODY = "function_body"
    private const val FORMAL_PARAMETER = "formal_parameter"
    private const val EXTERNAL_KEYWORD = "external"
    private val SIGNATURES = listOf("function_signature", "getter_signature", "setter_signature")
    private const val TRY_STATEMENT = "try_statement"
    private const val TRY_KEYWORD = "try"
    private const val EXPRESSION_BODY_MARKER = "=>"
    private val FREE_FUNCTION_PARENTS = setOf("program", "lambda_expression")
    private val NO_WILDCARD_CASE = Regex("(?s)(?!_\\s*=>).*")

    // A member's signature counts through the method signature around it, a declaration without a body not at all
    private val FREE_FUNCTION = MetricCondition.AllOf(
        listOf(MetricCondition.ParentMatches(FREE_FUNCTION_PARENTS), MetricCondition.Holds(::isNotExternal))
    )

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

        put("method_signature", setOf(Metric.FunctionComplexity, Metric.Function))
        SIGNATURES.forEach { signature ->
            put(signature, setOf(Metric.FunctionComplexityConditional(FREE_FUNCTION), Metric.FunctionConditional(FREE_FUNCTION)))
        }
        put("function_expression", setOf(Metric.FunctionComplexity))

        put(
            FUNCTION_BODY,
            setOf(
                Metric.FunctionBodyBesideSignature,
                Metric.FunctionBodyConditional(MetricCondition.AnyChildMatches(setOf(EXPRESSION_BODY_MARKER)))
            )
        )

        put(FORMAL_PARAMETER, setOf(Metric.ParameterConditional(MetricCondition.NoAncestorMatches(setOf(FORMAL_PARAMETER)))))

        listOf("comment", "documentation_comment").forEach { put(it, setOf(Metric.CommentLine)) }

        // The grammar lists the selectors of a chain side by side instead of nesting them, which MessageChain expects
        put(
            "selector",
            setOf(Metric.Counted(AvailableFileMetrics.MESSAGE_CHAINS, MetricCondition.Holds(DartMessageChains::completesChain)))
        )
    }

    private fun functionBlock(): Metric = Metric.FunctionBodyConditional(MetricCondition.ParentMatches(setOf(FUNCTION_BODY)))

    private fun isNotExternal(signature: SyntaxNode): Boolean = signature.prevSibling.orNull()?.type != EXTERNAL_KEYWORD

    private fun isCatchHandler(block: SyntaxNode): Boolean = block.parent.type == TRY_STATEMENT && block.prevSibling.type != TRY_KEYWORD
}
