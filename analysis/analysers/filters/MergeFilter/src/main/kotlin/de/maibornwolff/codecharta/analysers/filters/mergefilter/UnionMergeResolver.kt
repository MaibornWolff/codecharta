package de.maibornwolff.codecharta.analysers.filters.mergefilter

import de.maibornwolff.codecharta.model.MutableNode
import de.maibornwolff.codecharta.model.NodeMaxAttributeMerger
import de.maibornwolff.codecharta.model.NodeType
import de.maibornwolff.codecharta.util.Logger

internal class UnionMergeResolver(ignoreCase: Boolean) : MergeResolverStrategy(ignoreCase) {
    override fun mergeNode(nodeList: List<MutableNode>, node: MutableNode): List<MutableNode> {
        val matchCount = nodeList.count { nodesMatch(it, node) }
        if (matchCount == 0) {
            return nodeList + node
        }
        if (matchCount > 1) {
            warnAmbiguousMatch(node, matchCount)
            return nodeList + node
        }
        nodesMerged++
        return nodeList.map { if (nodesMatch(it, node)) mergeRecursively(it, node) else it }
    }

    override fun statsMessage(): String {
        val added = nodesProcessed - nodesMerged
        return "$nodesProcessed nodes were processed, $added were added and $nodesMerged were merged"
    }

    // A File and a Folder that share a name are genuinely distinct nodes — they own distinct 2.0 ids, so
    // merging them would flip one's type (NodeMaxAttributeMerger.createType prefers File) or, if both were
    // kept, collide at the writer's duplicate-id guard. Refuse only that clash; every other pairing (equal
    // types, or a type that is neither File nor Folder acting as a wildcard) merges by name as before.
    private fun nodesMatch(first: MutableNode, second: MutableNode): Boolean =
        nameFolding.namesMatch(first.name, second.name) && !isFileFolderClash(first.type, second.type)

    private fun isFileFolderClash(first: NodeType?, second: NodeType?): Boolean =
        (first == NodeType.File && second == NodeType.Folder) || (first == NodeType.Folder && second == NodeType.File)

    // [nodesMatch] is not transitive: a wildcard-typed node matches both a same-named File and a same-named
    // Folder — a pair the clash guard deliberately keeps apart — so merging into every match would corrupt both.
    private fun warnAmbiguousMatch(node: MutableNode, matchCount: Int) {
        Logger.warn {
            "Node '${node.name}' of type ${node.type} matches $matchCount same-named nodes of differing types; " +
                "keeping it as a separate node instead of merging it into any of them."
        }
    }

    private fun mergeRecursively(reference: MutableNode, incoming: MutableNode): MutableNode {
        val merged = NodeMaxAttributeMerger.merge(reference, listOf(incoming))
        merged.children.addAll(mergeNodeLists(listOf(reference.children.toList(), incoming.children.toList())))
        return merged
    }
}
