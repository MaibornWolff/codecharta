package de.maibornwolff.codecharta.analysers.filters.mergefilter

import de.maibornwolff.codecharta.model.NodeId
import de.maibornwolff.codecharta.model.Path

internal class NodeNameFolding(private val ignoreCase: Boolean) {
    // NFC-normalize before comparing so NFD (macOS) and NFC (Linux/git) spellings hash to the same node.
    // When ignoreCase, fold via uppercaseChar().lowercaseChar() — String.lowercase() is locale-aware and
    // can change string length ("İ"), so it disagrees with equals(ignoreCase) on the names that matter.
    private fun foldedName(name: String): String {
        val normalized = NodeId.normalizeName(name)
        return if (ignoreCase) normalized.map { it.uppercaseChar().lowercaseChar() }.joinToString("") else normalized
    }

    fun foldedEdges(path: Path): List<String> = path.edgesList.map { foldedName(it) }

    fun namesMatch(first: String, second: String): Boolean = foldedName(first) == foldedName(second)
}
