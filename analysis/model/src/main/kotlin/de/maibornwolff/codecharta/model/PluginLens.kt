package de.maibornwolff.codecharta.model

import com.google.gson.JsonElement

/**
 * The lens a plugin brings, `plugin:<id>`. Its manifest declares the shape of the node entries and of [data],
 * so CodeCharta never looks inside them: it only moves and unites the entries by node id.
 */
data class PluginLens(val dataVersion: Int, val nodes: Map<String, JsonElement> = emptyMap(), val data: JsonElement? = null) : Lens {
    fun rekeyed(treeBeforeRestructuring: Node, treeAfterRestructuring: Node, remapSegments: SegmentRemapping): PluginLens {
        if (nodes.isEmpty()) return this
        return copy(nodes = nodes.rekeyedBy(nodeIdRemapping(treeBeforeRestructuring, treeAfterRestructuring, remapSegments)))
    }

    companion object {
        const val KEY_PREFIX = "plugin:"

        fun keyOf(pluginId: String): String = KEY_PREFIX + pluginId
    }
}
