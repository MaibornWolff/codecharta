package de.maibornwolff.codecharta.analysers.filters.mergefilter

import com.google.gson.JsonElement
import de.maibornwolff.codecharta.model.BlacklistItem
import de.maibornwolff.codecharta.model.ClustersLens
import de.maibornwolff.codecharta.model.DomainLens
import de.maibornwolff.codecharta.model.LensMergeException
import de.maibornwolff.codecharta.model.LensSet
import de.maibornwolff.codecharta.model.MutableNode
import de.maibornwolff.codecharta.model.PluginLens
import de.maibornwolff.codecharta.model.Project
import de.maibornwolff.codecharta.model.ProjectBuilder
import de.maibornwolff.codecharta.model.carriesData
import de.maibornwolff.codecharta.model.nodeIdsOf
import de.maibornwolff.codecharta.util.Logger

class ProjectMerger(private val projects: List<Project>, private val nodeMerger: NodeMergerStrategy) {
    fun merge(): Project = when {
        areAllAPIVersionsCompatible() -> mergeCompatibleProjects()

        else -> throw MergeException("API versions not supported.")
    }

    private val mergedNodes: List<MutableNode> by lazy { mergeProjectNodes() }

    // A resolver can leave a node out of the merged tree, and no lens entry may outlive its node
    private val mergedNodeIds: Set<String> by lazy { nodeIdsOf(mergedNodes.single().toNode()) }

    private fun mergeCompatibleProjects(): Project = ProjectBuilder(nodes = mergedNodes, blacklist = mergeBlacklist())
        .withCommitHash(mergedCommitHash)
        .buildFromLenses(
            LensSet(
                metrics = mergedMetricsLens,
                dependency = mergedDependencyLens,
                domain = mergedDomainLens,
                clusters = resolvedClustersLens,
                opaqueLenses = mergedOpaqueLenses,
                pluginLenses = resolvedPluginLenses
            )
        )

    private val resolvedPluginLenses: Map<String, PluginLens>
        get() = mergedPluginLenses.mapValues { (pluginId, lens) ->
            if (lens.nodes.isEmpty()) return@mapValues lens
            val resolved = lens.keepingNodesOf(mergedNodeIds)
            val droppedCount = lens.nodes.size - resolved.nodes.size
            if (droppedCount > 0) {
                Logger.warn { "Dropping $droppedCount '${PluginLens.keyOf(pluginId)}' entries whose node is not in the merged map." }
            }
            resolved
        }

    private val mergedPluginLenses: Map<String, PluginLens> by lazy {
        val merged = LinkedHashMap<String, PluginLens>()
        projects.flatMap { it.lenses.pluginLenses.entries }.forEach { (pluginId, lens) ->
            merged[pluginId] = merged[pluginId]?.let { mergePluginLens(it, lens, pluginId) } ?: lens
        }
        merged
    }

    private fun mergePluginLens(existing: PluginLens, incoming: PluginLens, pluginId: String): PluginLens = try {
        existing.merge(incoming, pluginId)
    } catch (e: LensMergeException) {
        throw MergeException(e.message.orEmpty())
    }

    private val resolvedClustersLens: ClustersLens
        get() = if (mergedClustersLens.carriesData) mergedClustersLens.droppingUnresolvedMembers(mergedNodeIds) else mergedClustersLens

    private val mergedOpaqueLenses: Map<String, JsonElement> by lazy {
        val merged = LinkedHashMap<String, JsonElement>()
        projects.forEach { project ->
            project.lenses.opaqueLenses.forEach { (lensName, payload) -> mergeOpaqueLens(merged, lensName, payload) }
        }
        merged
    }

    private fun mergeOpaqueLens(merged: LinkedHashMap<String, JsonElement>, lensName: String, payload: JsonElement) {
        val existing = merged[lensName]
        when {
            existing == null || existing == payload || !existing.carriesData() -> merged[lensName] = payload
            !payload.carriesData() -> Unit
            else -> throw MergeException(
                "Opaque lens '$lensName' has conflicting payloads across inputs and cannot be merged. " +
                    "Reconcile the inputs so this lens is identical or present in only one file, then retry."
            )
        }
    }

    private val mergedDomainLens: DomainLens? by lazy {
        projects.mapNotNull { it.lenses.domain }.reduceOrNull { merged, lens -> merged.merge(lens) }
    }

    private val mergedClustersLens: ClustersLens by lazy {
        projects.map { it.lenses.clusters }.reduce { merged, lens ->
            merged.merge(
                lens
            )
        }
    }

    private val mergedCommitHash: String? by lazy { projects.firstNotNullOfOrNull { it.commitHash } }

    private val mergedMetricsLens by lazy { projects.map { it.lenses.metrics }.reduce { acc, lens -> acc.merge(lens) } }

    private val mergedDependencyLens by lazy {
        projects.map { it.lenses.dependency }.reduce { acc, lens -> acc.merge(lens) }
    }

    private fun areAllAPIVersionsCompatible(): Boolean {
        val unsupportedAPIVersions =
            projects
                .map {
                    it.apiVersion
                }.filter {
                    !Project.isAPIVersionCompatible(it)
                }

        return unsupportedAPIVersions.isEmpty()
    }

    private fun mergeProjectNodes(): List<MutableNode> {
        val mergedNodes =
            nodeMerger.mergeNodeLists(
                projects.map {
                    listOf(it.rootNode.toMutableNode())
                }
            )
        nodeMerger.logMergeStats()
        return mergedNodes
    }

    private fun mergeBlacklist(): MutableList<BlacklistItem> {
        val mergedBlacklist = mutableListOf<BlacklistItem>()
        projects.forEach { project ->
            project.blacklist.forEach {
                mergedBlacklist.add(it)
            }
        }
        return mergedBlacklist
            .distinctBy {
                it.toString()
            }.toMutableList()
    }
}
