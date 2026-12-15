package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.api.SwiftUse
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/** The types of a run by logical path, with what their declaration and extensions declare in them and their supertypes. */
internal class SwiftTypes {
    private val types = HashMap<List<String>, SwiftTypeInfo>()

    fun index(leaf: SwiftLeaf, declaration: SwiftDeclaration) {
        if (!leaf.canNest) return
        val info = types.getOrPut(leaf.path) { SwiftTypeInfo() }
        info.add(leaf, declaration)
        declaration.nestedTypes.forEach { nested ->
            val nestedLeaf = SwiftLeaf(leaf.file, leaf.path + nested.name, nested.kind, leaf.isFilePrivate || nested.isFilePrivate)
            info.nested.putIfAbsent(nested.name, nestedLeaf)
            index(nestedLeaf, nested)
        }
    }

    // Outer types first, so a nested type sees the supertypes of those around it
    fun resolveSupertypes(meaningsAt: (path: List<String>, file: List<String>, use: SwiftUse) -> List<SwiftLeaf>) {
        types.keys.sortedBy { it.size }.forEach { path ->
            val info = types.getValue(path)
            info.inheritanceClauses.forEach { (file, use) ->
                meaningsAt(path, file, use).filter { it.isType && it.path != path }.forEach { info.supertypes.add(it.path) }
            }
        }
    }

    fun nestedOf(type: List<String>, name: String): SwiftLeaf? = nestedOf(type, name, HashSet())

    fun isMemberOf(type: List<String>, name: String): Boolean = isMemberOf(type, name, HashSet())

    private fun nestedOf(type: List<String>, name: String, visited: MutableSet<List<String>>): SwiftLeaf? {
        if (!visited.add(type)) return null
        val info = types[type] ?: return null
        return info.nested[name] ?: info.supertypes.firstNotNullOfOrNull { nestedOf(it, name, visited) }
    }

    private fun isMemberOf(type: List<String>, name: String, visited: MutableSet<List<String>>): Boolean {
        if (!visited.add(type)) return false
        val info = types[type] ?: return false
        return name in info.members || info.supertypes.any { isMemberOf(it, name, visited) }
    }
}

private class SwiftTypeInfo {
    val nested = LinkedHashMap<String, SwiftLeaf>()
    val members = HashSet<String>()
    val inheritanceClauses = mutableListOf<Pair<List<String>, SwiftUse>>()
    val supertypes = LinkedHashSet<List<String>>()

    fun add(leaf: SwiftLeaf, declaration: SwiftDeclaration) {
        members.addAll(declaration.members)
        declaration.uses.filter { it.usage == TypeUsage.INHERITANCE }.forEach { inheritanceClauses.add(leaf.file to it) }
    }
}
