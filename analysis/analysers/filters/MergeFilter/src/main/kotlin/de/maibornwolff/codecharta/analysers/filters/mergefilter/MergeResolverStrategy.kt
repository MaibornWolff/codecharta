package de.maibornwolff.codecharta.analysers.filters.mergefilter

import de.maibornwolff.codecharta.model.MutableNode
import de.maibornwolff.codecharta.util.Logger

sealed class MergeResolverStrategy(ignoreCase: Boolean) : NodeMergerStrategy {
    internal val nameFolding = NodeNameFolding(ignoreCase)
    protected var nodesProcessed = 0
    protected var nodesMerged = 0

    final override fun mergeNodeLists(nodeLists: List<List<MutableNode>>): List<MutableNode> {
        if (nodeLists.isEmpty()) return listOf()
        return nodeLists.reduce { mergedNodeList, nextNodeList ->
            nextNodeList.fold(mergedNodeList) { accumulatedNodes, nextNode ->
                nodesProcessed++
                mergeNode(accumulatedNodes, nextNode)
            }
        }
    }

    protected abstract fun mergeNode(nodeList: List<MutableNode>, node: MutableNode): List<MutableNode>

    protected abstract fun statsMessage(): String

    final override fun logMergeStats() {
        Logger.info { statsMessage() }
        if (nodesMerged == 0) {
            Logger.warn { "No nodes were merged. Hierarchies may not match up." }
        }
    }
}
