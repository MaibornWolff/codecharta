package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind

/** The extensions of types the project does not declare, by module (extensions 3 and decision 9 of `swift.md`). */
internal class SwiftLibraryExtensions {
    private val types = HashMap<String, MutableMap<String, SwiftLeaf>>()
    private val extensionsByMember = HashMap<String, MutableMap<String, MutableList<SwiftLeaf>>>()

    /** The leaf of [extension] in [file]: the library type it extends, at that type's path in [module]. */
    fun add(file: List<String>, module: String, extension: SwiftDeclaration): SwiftLeaf {
        val name = extension.extendedType.single()
        val type = types
            .getOrPut(module) { HashMap() }
            .getOrPut(name) { SwiftLeaf(file, listOf(module, name), SwiftDeclarationKind.EXTENSION) }
        val leaf = type.copy(file = file)
        val membersOfModule = extensionsByMember.getOrPut(module) { HashMap() }
        extension.members.forEach { member ->
            membersOfModule.getOrPut(member) { mutableListOf() }.add(leaf.copy(isFilePrivate = extension.isFilePrivate))
        }
        return leaf
    }

    fun typeNamed(module: String, name: String): SwiftLeaf? = types[module]?.get(name)

    fun isLibraryType(path: List<String>): Boolean = path.size == TOP_LEVEL_PATH_SIZE && typeNamed(path.first(), path.last()) != null

    /** The extensions in [module] that add [member] and that [file] sees. */
    fun addingMember(module: String, member: String, file: List<String>): List<SwiftLeaf> =
        extensionsByMember[module]?.get(member).orEmpty().filter { !it.isFilePrivate || it.file == file }

    private companion object {
        const val TOP_LEVEL_PATH_SIZE = 2
    }
}
