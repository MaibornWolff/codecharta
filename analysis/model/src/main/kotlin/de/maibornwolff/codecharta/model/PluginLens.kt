package de.maibornwolff.codecharta.model

import com.google.gson.JsonElement

/**
 * The lens a plugin brings, `plugin:<id>`. Its manifest declares the shape of the node entries and of [data],
 * so CodeCharta never looks inside them: it only moves and unites the entries by node id.
 */
data class PluginLens(val dataVersion: Int, val nodes: Map<String, JsonElement> = emptyMap(), val data: JsonElement? = null) : Lens {
    /**
     * Two inputs may describe different nodes, but never the same node or the lens-wide data differently:
     * without knowing the content there is no way to reconcile them, so the merge is refused.
     */
    fun merge(other: PluginLens, pluginId: String): PluginLens {
        val lensKey = keyOf(pluginId)
        if (dataVersion != other.dataVersion) {
            throw LensMergeException("Cannot merge '$lensKey': the inputs carry dataVersion $dataVersion and ${other.dataVersion}.")
        }
        val mergedNodes = mergeByKey(nodes, other.nodes) { nodeId, existing, incoming -> sameEntry(existing, incoming, nodeId, lensKey) }
        return PluginLens(dataVersion, mergedNodes, mergeData(other.data, lensKey))
    }

    private fun sameEntry(existing: JsonElement, incoming: JsonElement, nodeId: String, lensKey: String): JsonElement {
        if (existing != incoming) throw LensMergeException("Cannot merge '$lensKey': node '$nodeId' has different entries in the inputs.")
        return existing
    }

    private fun mergeData(otherData: JsonElement?, lensKey: String): JsonElement? = when {
        data == null -> otherData
        otherData == null || data == otherData -> data
        else -> throw LensMergeException("Cannot merge '$lensKey': the inputs carry different data.")
    }

    fun keepingNodesOf(nodeIds: Set<String>): PluginLens = copy(nodes = nodes.filterKeys { it in nodeIds })

    fun rekeyed(treeBeforeRestructuring: Node, treeAfterRestructuring: Node, remapSegments: SegmentRemapping): PluginLens {
        if (nodes.isEmpty()) return this
        return copy(nodes = nodes.rekeyedBy(nodeIdRemapping(treeBeforeRestructuring, treeAfterRestructuring, remapSegments)))
    }

    companion object {
        const val KEY_PREFIX = "plugin:"

        fun keyOf(pluginId: String): String = KEY_PREFIX + pluginId
    }
}
