package de.maibornwolff.codecharta.analysers.tools.validation

import de.maibornwolff.codecharta.model.NodeType
import org.json.JSONArray
import org.json.JSONObject

class DeclaredNodeIds private constructor(val all: Set<String>, val files: Set<String>) {
    companion object {
        fun of(document: JSONObject): DeclaredNodeIds {
            val nodeIds = HashSet<String>()
            val fileNodeIds = HashSet<String>()
            val roots = document.optJSONArray("files") ?: JSONArray()
            for (index in 0 until roots.length()) {
                collectNodeIds(roots.getJSONObject(index), nodeIds, fileNodeIds)
            }
            return DeclaredNodeIds(nodeIds, fileNodeIds)
        }

        private fun collectNodeIds(fileNode: JSONObject, nodeIds: MutableSet<String>, fileNodeIds: MutableSet<String>) {
            val id = fileNode.getString("id")
            nodeIds.add(id)
            if (fileNode.optString("type") == NodeType.File.name) fileNodeIds.add(id)
            val children: JSONArray = fileNode.optJSONArray("children") ?: return
            for (index in 0 until children.length()) {
                collectNodeIds(children.getJSONObject(index), nodeIds, fileNodeIds)
            }
        }
    }
}
