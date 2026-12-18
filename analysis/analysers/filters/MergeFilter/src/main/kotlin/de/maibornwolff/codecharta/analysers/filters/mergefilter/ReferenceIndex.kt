package de.maibornwolff.codecharta.analysers.filters.mergefilter

import de.maibornwolff.codecharta.model.MutableNode
import de.maibornwolff.codecharta.model.Path

internal class ReferenceIndex(referenceLeaves: Map<Path, MutableNode>, nameFolding: NodeNameFolding) {
    val pathByFoldedEdges: Map<List<String>, Path> =
        LinkedHashMap<List<String>, Path>().apply {
            referenceLeaves.keys.forEach { putIfAbsent(nameFolding.foldedEdges(it), it) }
        }

    val pathsByContentHash: Map<String, List<Path>> =
        referenceLeaves.entries
            .mapNotNull { (path, node) -> node.checksum?.takeIf(String::isNotEmpty)?.let { it to path } }
            .groupBy({ it.first }, { it.second })

    val foldedPaths: List<Pair<Path, List<String>>> =
        referenceLeaves.keys.filter { !it.isTrivial }.map { it to nameFolding.foldedEdges(it) }
}
