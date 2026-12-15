package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.SwiftFile
import de.maibornwolff.treesitter.excavationsite.api.SwiftUse
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/**
 * A declaration a name can mean: its file, its logical path (module plus names) and its kind. A library type the module
 * extends has the kind extension: a name walks through it to the types its extensions nest, but never means it.
 */
internal data class SwiftLeaf(
    val file: List<String>,
    val path: List<String>,
    val kind: SwiftDeclarationKind,
    val isFilePrivate: Boolean = false
) {
    val isType: Boolean get() = kind.isType()
    val isLibraryType: Boolean get() = kind == SwiftDeclarationKind.EXTENSION
    val canNest: Boolean get() = isType || isLibraryType
}

private val TYPE_KINDS = setOf(
    SwiftDeclarationKind.CLASS,
    SwiftDeclarationKind.STRUCT,
    SwiftDeclarationKind.ACTOR,
    SwiftDeclarationKind.ENUM,
    SwiftDeclarationKind.PROTOCOL,
    SwiftDeclarationKind.TYPE_ALIAS
)

internal fun SwiftDeclarationKind.isType(): Boolean = this in TYPE_KINDS

/** Where a name is written: its file and module, and the logical paths of the types around it, the innermost first. */
internal data class SwiftScope(val file: List<String>, val module: String, val enclosingTypes: List<List<String>> = emptyList())

/**
 * The declarations of the Swift files of a run, and the lookup of `swift.md` over them. Everything is worked out when the
 * run starts, in file order, so the files of the run, analysed in parallel, only read it.
 */
internal class SwiftIndex(files: List<List<String>>, private val modules: SwiftModules, factsOf: (List<String>) -> SwiftFile) {
    private val facts = files.associateWith(factsOf)
    private val topLevel = HashMap<String, MutableMap<String, MutableList<SwiftLeaf>>>()
    private val types = HashMap<List<String>, SwiftTypeInfo>()
    private val extendedTypes = HashMap<Pair<List<String>, SwiftDeclaration>, SwiftLeaf?>()
    private val reexports = HashMap<String, MutableSet<String>>()
    private val libraryTypes = HashMap<String, MutableMap<String, SwiftLeaf>>()

    init {
        files.forEach { file -> indexDeclarations(file) }
        files.forEach { file -> indexExtensions(file) }
        types.keys.sortedBy { it.size }.forEach { path -> resolveSupertypes(path) }
    }

    /** The type an extension in [file] extends, null for a type the project does not declare. */
    fun extendedTypeOf(file: List<String>, extension: SwiftDeclaration): SwiftLeaf? = extendedTypes[file to extension]

    /** The declarations a written name means in [scope], following its chain through nested types. */
    fun meaningsOf(use: SwiftUse, scope: SwiftScope): List<SwiftLeaf> {
        val rest = use.segments.drop(1)
        val meanings = when (val head = headOf(use.segments.first(), scope)) {
            is SwiftHead.Leaves -> head.leaves.map { walk(it, rest) }
            is SwiftHead.Module -> inModule(head.name, rest, scope.file)
            else -> emptyList()
        }
        return meanings.filterNot { it.isLibraryType }.distinct()
    }

    private fun inModule(module: String, names: List<String>, file: List<String>): List<SwiftLeaf> {
        val name = names.firstOrNull() ?: return emptyList()
        return visibleIn(module, name, file).map { walk(it, names.drop(1)) }
    }

    /** The kind a use of [target] has: an inheritance clause that names a protocol implements it. */
    fun usageOf(use: SwiftUse, target: SwiftLeaf, declaringKind: SwiftDeclarationKind): TypeUsage {
        val implementsProtocol = target.kind == SwiftDeclarationKind.PROTOCOL && declaringKind != SwiftDeclarationKind.PROTOCOL
        return if (use.usage == TypeUsage.INHERITANCE && implementsProtocol) TypeUsage.IMPLEMENTATION else use.usage
    }

    private fun headOf(name: String, scope: SwiftScope): SwiftHead {
        scope.enclosingTypes.forEach { type ->
            nestedOf(type, name, HashSet())?.let { return SwiftHead.Leaves(listOf(it)) }
            if (isMemberOf(type, name, HashSet())) return SwiftHead.Member
        }
        ownModuleLeaves(name, scope).takeIf { it.isNotEmpty() }?.let { return SwiftHead.Leaves(it) }
        importedLeaves(name, scope.file).takeIf { it.isNotEmpty() }?.let { return SwiftHead.Leaves(it) }
        libraryTypesNamed(name, scope).takeIf { it.isNotEmpty() }?.let { return SwiftHead.Leaves(it) }
        return if (name in modules.names) SwiftHead.Module(name) else SwiftHead.None
    }

    // A file's own private declaration comes before another file's declaration of the name
    private fun ownModuleLeaves(name: String, scope: SwiftScope): List<SwiftLeaf> {
        val leaves = topLevel[scope.module]?.get(name).orEmpty()
        val ownPrivate = leaves.filter { it.isFilePrivate && it.file == scope.file }
        return ownPrivate.ifEmpty { leaves.filter { !it.isFilePrivate } }
    }

    private fun importedLeaves(name: String, file: List<String>): List<SwiftLeaf> = importsOf(file)
        .filter { (_, onlyName) -> onlyName == null || onlyName == name }
        .flatMap { (module, _) -> visibleIn(module, name, file) }

    // A library type extended in the own module or in an imported one (decision 8)
    private fun libraryTypesNamed(name: String, scope: SwiftScope): List<SwiftLeaf> =
        (listOf(scope.module) + importsOf(scope.file).filter { (_, onlyName) -> onlyName == null }.map { it.first })
            .distinct()
            .mapNotNull { module -> libraryTypes[module]?.get(name) }

    private fun visibleIn(module: String, name: String, file: List<String>): List<SwiftLeaf> =
        topLevel[module]?.get(name).orEmpty().filter { !it.isFilePrivate || it.file == file }

    // The modules a file imports, each with the one name a scoped import lets through, and the modules they pass on
    private fun importsOf(file: List<String>): List<Pair<String, String?>> = facts[file]
        ?.imports
        .orEmpty()
        .filter { it.module in modules.names }
        .flatMap { import ->
            if (import.declaration !=
                null
            ) {
                listOf(import.module to import.declaration)
            } else {
                reexportClosureOf(import.module).map { it to null }
            }
        }

    private fun reexportClosureOf(module: String): List<String> {
        val closure = linkedSetOf(module)
        val pending = ArrayDeque(listOf(module))
        while (pending.isNotEmpty()) reexports[pending.removeFirst()].orEmpty().filter { closure.add(it) }.forEach { pending.add(it) }
        return closure.toList()
    }

    private fun walk(leaf: SwiftLeaf, rest: List<String>): SwiftLeaf {
        var current = leaf
        for (name in rest) current = (if (current.canNest) nestedOf(current.path, name, HashSet()) else null) ?: break
        return current
    }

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

    private fun indexDeclarations(file: List<String>) {
        val module = modules.moduleOf(file)
        val declarations = facts.getValue(file).declarations
        declarations.filter { it.kind != SwiftDeclarationKind.EXTENSION }.forEach { declaration ->
            val leaf = SwiftLeaf(file, listOf(module, declaration.name), declaration.kind, declaration.isFilePrivate)
            topLevel.getOrPut(module) { HashMap() }.getOrPut(declaration.name) { mutableListOf() }.add(leaf)
            indexType(leaf, declaration)
        }
        facts.getValue(file).imports.filter { it.isExported }.forEach { reexports.getOrPut(module) { HashSet() }.add(it.module) }
    }

    private fun indexType(leaf: SwiftLeaf, declaration: SwiftDeclaration) {
        if (!leaf.canNest) return
        val info = types.getOrPut(leaf.path) { SwiftTypeInfo() }
        info.add(leaf, declaration)
        declaration.nestedTypes.forEach { nested ->
            val nestedLeaf = SwiftLeaf(leaf.file, leaf.path + nested.name, nested.kind, leaf.isFilePrivate || nested.isFilePrivate)
            info.nested.putIfAbsent(nested.name, nestedLeaf)
            indexType(nestedLeaf, nested)
        }
    }

    private fun indexExtensions(file: List<String>) {
        val scope = SwiftScope(file, modules.moduleOf(file))
        facts.getValue(file).declarations.filter { it.kind == SwiftDeclarationKind.EXTENSION }.forEach { extension ->
            val extended = meaningsOf(SwiftUse(extension.extendedType), scope).firstOrNull { it.isType }
            extendedTypes[file to extension] = extended
            if (extended != null) indexType(SwiftLeaf(file, extended.path, extended.kind, extended.isFilePrivate), extension)
            if (extended == null && extension.extendedType.size == 1) indexLibraryType(file, scope.module, extension)
        }
    }

    private fun indexLibraryType(file: List<String>, module: String, extension: SwiftDeclaration) {
        val name = extension.extendedType.single()
        val leaf = libraryTypes
            .getOrPut(module) {
                HashMap()
            }.getOrPut(name) { SwiftLeaf(file, listOf(module, name), SwiftDeclarationKind.EXTENSION) }
        indexType(leaf.copy(file = file), extension)
    }

    // Inheritance clauses are read where their type stands, so a nested type sees the supertypes of those around it
    private fun resolveSupertypes(path: List<String>) {
        val info = types.getValue(path)
        info.inheritanceClauses.forEach { (file, use) ->
            val scope = SwiftScope(file, modules.moduleOf(file), outerTypesOf(path))
            meaningsOf(use, scope).filter { it.isType && it.path != path }.forEach { info.supertypes.add(it.path) }
        }
    }
}

private sealed interface SwiftHead {
    data class Leaves(val leaves: List<SwiftLeaf>) : SwiftHead

    data class Module(val name: String) : SwiftHead

    data object Member : SwiftHead

    data object None : SwiftHead
}

/** What the declaration and the extensions of one type declare in it, and the supertypes its inheritance clauses name. */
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

/** The paths of the types around the type of [path], the innermost first; a path is its module plus its names. */
internal fun outerTypesOf(path: List<String>): List<List<String>> = (path.size - 1 downTo 2).map { path.subList(0, it) }
