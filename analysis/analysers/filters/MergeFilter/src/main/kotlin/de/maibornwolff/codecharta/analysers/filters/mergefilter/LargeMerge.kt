package de.maibornwolff.codecharta.analysers.filters.mergefilter

import de.maibornwolff.codecharta.model.BlacklistItem
import de.maibornwolff.codecharta.model.Edge
import de.maibornwolff.codecharta.model.LensSet
import de.maibornwolff.codecharta.model.Node
import de.maibornwolff.codecharta.model.NodeType
import de.maibornwolff.codecharta.model.Project
import de.maibornwolff.codecharta.model.SegmentRemapping

class LargeMerge {
    companion object {
        private const val ROOT_NODE_NAME = "root"

        fun wrapProjectInFolder(project: Project, prefix: String): Project {
            require(project.rootNode.name == ROOT_NODE_NAME) {
                "Input project structure doesn't have '/root/' as a base folder. If that's intended open an issue."
            }
            val invalidatedLenses = project.lenses.dataBearingOpaqueLensNames
            require(invalidatedLenses.isEmpty()) {
                "Cannot '--large' merge '${project.projectName}': opaque lens(es) ${invalidatedLenses.joinToString()} " +
                    "may reference node ids that re-pathing into a subfolder would invalidate. " +
                    "Merge without '--large' or open an issue."
            }
            val movedNodes = moveNodesIntoFolder(project.rootNode, prefix)
            return Project(
                projectName = project.projectName,
                nodes = movedNodes,
                apiVersion = project.apiVersion,
                lenses = lensesMovedIntoFolder(project, movedNodes.single(), prefix),
                blacklist = addFolderToBlackListPaths(project.blacklist, prefix),
                commitHash = project.commitHash
            )
        }

        private fun lensesMovedIntoFolder(project: Project, movedRoot: Node, prefix: String): LensSet {
            val lenses = project.lenses
            val remapping = movedIntoFolder(prefix)
            return lenses.copy(
                dependency = lenses.dependency
                    .copy(edges = addFolderToEdgePaths(lenses.dependency.edges, prefix))
                    .underNamespace(prefix)
                    .rekeyed(project.rootNode, movedRoot, remapping),
                domain = lenses.domain?.rekeyed(project.rootNode, movedRoot, remapping),
                clusters = lenses.clusters.rekeyed(project.rootNode, movedRoot, remapping),
                pluginLenses = lenses.pluginLenses.mapValues { (_, lens) -> lens.rekeyed(project.rootNode, movedRoot, remapping) }
            )
        }

        // The root itself stays the root and keeps its id; everything below it gains the prefix folder.
        private fun movedIntoFolder(folderName: String): SegmentRemapping =
            { segments -> if (segments.isEmpty()) segments else listOf(folderName) + segments }

        private fun moveNodesIntoFolder(root: Node, folderName: String): List<Node> {
            val folderNode = Node(
                name = folderName,
                type = NodeType.Folder,
                children = root.children
            )
            val mutableRoot = root.toMutableNode()
            mutableRoot.children = mutableSetOf(folderNode.toMutableNode())
            return listOf(mutableRoot.toNode())
        }

        private fun addFolderToEdgePaths(edges: List<Edge>, folderName: String): List<Edge> = edges.map { edge ->
            edge.withEndpoints(
                fromNodeName = insertFolderIntoPath(edge.fromNodeName, folderName),
                toNodeName = insertFolderIntoPath(edge.toNodeName, folderName)
            )
        }

        private fun addFolderToBlackListPaths(blacklist: List<BlacklistItem>, folderName: String): List<BlacklistItem> =
            blacklist.map { item ->
                BlacklistItem(
                    path = insertFolderIntoPath(item.path, folderName),
                    type = item.type
                )
            }

        private fun insertFolderIntoPath(path: String, folderName: String): String {
            val rootRegex = Regex("^/root/")
            require(rootRegex.containsMatchIn(path)) {
                "Input project structure doesn't have '/root/' as a base folder. If that's intended open an issue."
            }
            return path.replace(Regex("^/root/"), "/root/$folderName/")
        }
    }
}
