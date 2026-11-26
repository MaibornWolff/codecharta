package de.maibornwolff.treesitter.excavationsite.integration.metrics.calculators

import de.maibornwolff.treesitter.excavationsite.integration.metrics.domain.AvailableFunctionMetrics
import de.maibornwolff.treesitter.excavationsite.integration.metrics.domain.CalculationContext
import de.maibornwolff.treesitter.excavationsite.integration.metrics.ports.MetricNodeTypes
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.orNull
import de.maibornwolff.treesitter.excavationsite.shared.infrastructure.walker.NodeTypeMatcher
import kotlin.math.round

abstract class MetricPerFunctionCalc {
    abstract val metric: AvailableFunctionMetrics

    protected class OpenFunction(val index: Int, val startByte: Int, var endRow: Int, var endColumn: Int) {
        var isInBody = false
        var body: FunctionBodyBounds? = null

        fun hasEndedBefore(node: SyntaxNode): Boolean = node.startRow > endRow || (node.startRow == endRow && startsAfterEndOnSameRow(node))

        private fun startsAfterEndOnSameRow(node: SyntaxNode): Boolean = node.startColumn > endColumn || endsAtLineStart

        private val endsAtLineStart: Boolean get() = endColumn == 0
    }

    protected class FunctionBodyBounds(body: SyntaxNode, val isDelimited: Boolean) {
        private val startRow = body.startRow
        private val startColumn = body.startColumn
        private val endRow = body.endRow
        private val endColumn = body.endColumn

        fun startsWith(node: SyntaxNode): Boolean = node.startRow == startRow && node.startColumn == startColumn

        fun endsWith(node: SyntaxNode): Boolean = node.endRow == endRow && node.endColumn == endColumn
    }

    private val openFunctions = ArrayDeque<OpenFunction>()

    protected val currentFunction: OpenFunction?
        get() = openFunctions.lastOrNull()

    protected val isInFunction: Boolean
        get() = openFunctions.isNotEmpty()

    protected val isInFunctionBody: Boolean
        get() = currentFunction?.isInBody == true

    private val metricPerFunction = mutableListOf<Int>()

    abstract fun processMetricForNode(nodeContext: CalculationContext)

    protected fun updateInFunctionStatus(nodeContext: CalculationContext, nodeTypeProvider: MetricNodeTypes) {
        val node = nodeContext.node
        val nodeType = node.type

        extendOverBodyBesideSignature(node, nodeTypeProvider)
        closeFunctionsEndedBefore(node, nodeTypeProvider)
        enterFunctionBodyIfReached(node, nodeType, nodeTypeProvider)

        if (NodeTypeMatcher.isNodeTypeAllowed(node, nodeType, nodeTypeProvider.numberOfFunctionsNodeTypes) && !isOpenedBy(node)) {
            openFunction(node)
        }
    }

    private fun closeFunctionsEndedBefore(node: SyntaxNode, nodeTypeProvider: MetricNodeTypes) {
        if (isCommentBeforeBodyBesideSignature(node, nodeTypeProvider)) return
        while (currentFunction?.hasEndedBefore(node) == true) {
            openFunctions.removeLast()
        }
    }

    // The cheap checks first: this runs for every node of every language
    private fun extendOverBodyBesideSignature(node: SyntaxNode, nodeTypeProvider: MetricNodeTypes) {
        val function = currentFunction ?: return
        if (function.isInBody ||
            !NodeTypeMatcher.isNodeTypeAllowed(node, node.type, nodeTypeProvider.functionBodyBesideSignatureNodeTypes)
        ) {
            return
        }
        if (signatureBefore(node, nodeTypeProvider)?.startByte == function.startByte) {
            function.endRow = node.endRow
            function.endColumn = node.endColumn
        }
    }

    private fun signatureBefore(body: SyntaxNode, nodeTypeProvider: MetricNodeTypes): SyntaxNode? =
        generateSequence(body.prevSibling.orNull()) { it.prevSibling.orNull() }.firstOrNull { !isComment(it, nodeTypeProvider) }

    private fun isCommentBeforeBodyBesideSignature(node: SyntaxNode, nodeTypeProvider: MetricNodeTypes): Boolean =
        currentFunction?.isInBody == false &&
            nodeTypeProvider.functionBodyBesideSignatureNodeTypes.simpleNodeTypes.isNotEmpty() &&
            (isComment(node, nodeTypeProvider) || isComment(node.parent, nodeTypeProvider))

    private fun isComment(node: SyntaxNode, nodeTypeProvider: MetricNodeTypes): Boolean =
        NodeTypeMatcher.isNodeTypeAllowed(node, node.type, nodeTypeProvider.commentLineNodeTypes)

    private fun enterFunctionBodyIfReached(node: SyntaxNode, nodeType: String, nodeTypeProvider: MetricNodeTypes) {
        val function = currentFunction ?: return
        if (!function.isInBody && NodeTypeMatcher.isNodeTypeAllowed(node, nodeType, nodeTypeProvider.functionBodyNodeTypes)) {
            function.isInBody = true
        }
    }

    private fun isOpenedBy(node: SyntaxNode): Boolean = currentFunction?.startByte == node.startByte && currentFunction?.isInBody == false

    private fun openFunction(node: SyntaxNode) {
        openFunctions.addLast(OpenFunction(metricPerFunction.size, node.startByte, node.endRow, node.endColumn))
        metricPerFunction.add(0)
    }

    fun addToMetricForFunction(value: Int) {
        val function = currentFunction ?: return
        addToMetricOfFunction(function.index, value)
    }

    protected fun addToMetricOfFunction(index: Int, value: Int) {
        metricPerFunction[index] += value
    }

    fun getMeasureMetricsForMetricType(): Map<String, Double> = measuresOf(metric, getMetricPerFunction())

    fun getMetricPerFunction(): List<Int> = metricPerFunction

    companion object {
        /** The maximum, minimum, mean and median of [metric] over the functions of a file, all 0 for a file without any. */
        fun measuresOf(metric: AvailableFunctionMetrics, metricPerFunction: List<Int>): Map<String, Double> {
            val metricName = metric.metricName
            return mapOf(
                "max_${metricName}_per_function" to (metricPerFunction.maxOrNull() ?: 0).toDouble(),
                "min_${metricName}_per_function" to (metricPerFunction.minOrNull() ?: 0).toDouble(),
                "mean_${metricName}_per_function" to calculateMean(metricPerFunction),
                "median_${metricName}_per_function" to calculateMedian(metricPerFunction)
            )
        }

        private fun calculateMean(metrics: List<Int>): Double {
            if (metrics.isEmpty()) return 0.0
            val mean = metrics.sum().toDouble() / metrics.size
            return (round(mean * 100) / 100)
        }

        private fun calculateMedian(metrics: List<Int>): Double {
            if (metrics.isEmpty()) return 0.0
            val sorted = metrics.sorted()
            val size = sorted.size
            val median = if (size % 2 == 1) {
                sorted[size / 2].toDouble()
            } else {
                (sorted[size / 2 - 1] + sorted[size / 2]) / 2.0
            }
            return (round(median * 100) / 100)
        }
    }
}
