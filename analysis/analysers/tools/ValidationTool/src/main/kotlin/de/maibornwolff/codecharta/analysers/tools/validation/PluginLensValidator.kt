package de.maibornwolff.codecharta.analysers.tools.validation

import de.maibornwolff.codecharta.model.PluginLens
import de.maibornwolff.codecharta.util.Logger
import org.everit.json.schema.Schema
import org.everit.json.schema.ValidationException
import org.json.JSONObject

class PluginLensValidator(manifests: List<PluginManifest>) {
    private val manifestsById = manifests.associateBy { it.id }

    fun validate(document: JSONObject, declaredNodeIds: DeclaredNodeIds) {
        val lenses = document.optJSONObject("lenses") ?: return
        val problems = lenses
            .keySet()
            .filter { it.startsWith(PluginLens.KEY_PREFIX) }
            .sorted()
            .flatMap { lensKey -> problemsOf(lensKey, lenses.getJSONObject(lensKey), declaredNodeIds.all) }
        if (problems.isNotEmpty()) {
            throw PluginLensException("This cc.json has plugin lenses that do not match their plugin: ${problems.joinToString("; ")}.")
        }
    }

    private fun problemsOf(lensKey: String, lens: JSONObject, nodeIds: Set<String>): List<String> {
        val pluginId = lensKey.removePrefix(PluginLens.KEY_PREFIX)
        val manifest = manifestsById[pluginId]
        if (manifest == null) {
            Logger.warn { "Lens '$lensKey' was not checked against its plugin: no --plugin declares the plugin '$pluginId'." }
            return emptyList()
        }
        val plugin = "plugin '$pluginId' ${manifest.version}"
        val declared = manifest.lens ?: return listOf("'$lensKey' is a plugin lens, but $plugin declares no lens")
        val dataVersion = lens.getInt(DATA_VERSION_KEY)
        if (dataVersion != declared.dataVersion) {
            return listOf("'$lensKey' has dataVersion $dataVersion, but $plugin declares dataVersion ${declared.dataVersion}")
        }
        return nodeProblems(lensKey, lens, declared, nodeIds) + dataProblems(lensKey, lens, declared)
    }

    private fun nodeProblems(lensKey: String, lens: JSONObject, declared: DeclaredPluginLens, nodeIds: Set<String>): List<String> {
        val nodes = lens.optJSONObject(NODES_KEY)
        if (nodes == null || nodes.isEmpty) return emptyList()
        val nodeSchema = declared.nodeSchema ?: return listOf("'$lensKey' carries nodes, but its plugin declares no nodeSchema")
        return nodes.keySet().sorted().flatMap { nodeId ->
            val unknownNode = if (nodeId in nodeIds) emptyList() else listOf("'$lensKey' has an entry for unknown node id '$nodeId'")
            unknownNode + violationsOf(nodeSchema, nodes.get(nodeId)).map { "'$lensKey' node '$nodeId': $it" }
        }
    }

    private fun dataProblems(lensKey: String, lens: JSONObject, declared: DeclaredPluginLens): List<String> {
        if (!lens.has(DATA_KEY)) return emptyList()
        val dataSchema = declared.dataSchema ?: return listOf("'$lensKey' carries data, but its plugin declares no dataSchema")
        return violationsOf(dataSchema, lens.get(DATA_KEY)).map { "'$lensKey' data: $it" }
    }

    private fun violationsOf(schema: Schema, value: Any): List<String> = try {
        schema.validate(value)
        emptyList()
    } catch (e: ValidationException) {
        e.allMessages
    }

    companion object {
        private const val DATA_VERSION_KEY = "dataVersion"
        private const val NODES_KEY = "nodes"
        private const val DATA_KEY = "data"
    }
}

class PluginLensException(message: String) : RuntimeException(message)
