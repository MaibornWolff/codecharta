package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.SwiftFile
import de.maibornwolff.treesitter.excavationsite.api.SwiftUse
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/** Where a name is written: its file and module, and the logical paths of the types around it, the innermost first. */
internal data class SwiftScope(val file: List<String>, val module: String, val enclosingTypes: List<List<String>> = emptyList())

/**
 * The declarations of the Swift files of a run, and the lookup of `swift.md` over them. Everything is worked out when the
 * run starts, in file order, so the files of the run, analysed in parallel, only read it.
 */
internal class SwiftIndex(files: List<List<String>>, private val modules: SwiftModules, factsOf: (List<String>) -> SwiftFile) {
    private val facts = files.associateWith(factsOf)
    private val topLevel = HashMap<String, MutableMap<String, MutableList<SwiftLeaf>>>()
    private val types = SwiftTypes()
    private val extendedTypes = HashMap<Pair<List<String>, SwiftDeclaration>, SwiftLeaf?>()
    private val reexports = HashMap<String, MutableSet<String>>()
    private val libraryExtensions = SwiftLibraryExtensions()

    init {
        files.forEach { file -> indexDeclarations(file) }
        files.forEach { file -> indexExtensions(file) }
        types.resolveSupertypes { path, file, use -> meaningsOf(use, SwiftScope(file, modules.moduleOf(file), outerTypesOf(path))) }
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

    /** The extensions of library types that add the member [use] names and that [scope] sees (decision 9). */
    fun extensionsAdding(use: SwiftUse, scope: SwiftScope): List<SwiftLeaf> {
        if (isOwnMemberOfSelf(use, scope)) return emptyList()
        return modulesSeenWhole(scope).flatMap { module -> libraryExtensions.addingMember(module, use.segments.last(), scope.file) }
    }

    // `self.name` means the member of the project type around it when that type declares the name
    private fun isOwnMemberOfSelf(use: SwiftUse, scope: SwiftScope): Boolean {
        val type = scope.enclosingTypes.firstOrNull() ?: return false
        val isOnSelf = use.segments.size == SELF_MEMBER_SEGMENTS
        return isOnSelf && !libraryExtensions.isLibraryType(type) && types.isMemberOf(type, use.segments.last())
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
            types.nestedOf(type, name)?.let { return SwiftHead.Leaves(listOf(it)) }
            if (types.isMemberOf(type, name)) return SwiftHead.Member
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
        modulesSeenWhole(scope).mapNotNull { module -> libraryExtensions.typeNamed(module, name) }

    private fun modulesSeenWhole(scope: SwiftScope): List<String> =
        (listOf(scope.module) + importsOf(scope.file).filter { (_, onlyName) -> onlyName == null }.map { it.first }).distinct()

    private fun visibleIn(module: String, name: String, file: List<String>): List<SwiftLeaf> =
        topLevel[module]?.get(name).orEmpty().filter { !it.isFilePrivate || it.file == file }

    // The modules a file imports, each with the one name a scoped import lets through, and the modules they pass on
    private fun importsOf(file: List<String>): List<Pair<String, String?>> {
        val implicitImport = listOfNotNull(modules.implicitImportOf(modules.moduleOf(file)))
        val explicitImports = facts[file]?.imports.orEmpty().filter { it.module in modules.names }
        return implicitImport.flatMap { reexportClosureOf(it).map { module -> module to null } } +
            explicitImports.flatMap { import ->
                import.declaration?.let { listOf(import.module to it) } ?: reexportClosureOf(import.module).map { it to null }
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
        for (name in rest) current = (if (current.canNest) types.nestedOf(current.path, name) else null) ?: break
        return current
    }

    private fun indexDeclarations(file: List<String>) {
        val module = modules.moduleOf(file)
        val declarations = facts.getValue(file).declarations
        declarations.filter { it.kind != SwiftDeclarationKind.EXTENSION }.forEach { declaration ->
            val leaf = SwiftLeaf(file, listOf(module, declaration.name), declaration.kind, declaration.isFilePrivate)
            topLevel.getOrPut(module) { HashMap() }.getOrPut(declaration.name) { mutableListOf() }.add(leaf)
            types.index(leaf, declaration)
        }
        facts.getValue(file).imports.filter { it.isExported }.forEach { reexports.getOrPut(module) { HashSet() }.add(it.module) }
    }

    private fun indexExtensions(file: List<String>) {
        val scope = SwiftScope(file, modules.moduleOf(file))
        facts.getValue(file).declarations.filter { it.kind == SwiftDeclarationKind.EXTENSION }.forEach { extension ->
            val extended = meaningsOf(SwiftUse(extension.extendedType), scope).firstOrNull { it.isType }
            extendedTypes[file to extension] = extended
            if (extended != null) types.index(SwiftLeaf(file, extended.path, extended.kind, extended.isFilePrivate), extension)
            val extendsLibraryType = extended == null && extension.extendedType.size == 1
            if (extendsLibraryType) types.index(libraryExtensions.add(file, scope.module, extension), extension)
        }
    }
}

private const val SELF_MEMBER_SEGMENTS = 2

private sealed interface SwiftHead {
    data class Leaves(val leaves: List<SwiftLeaf>) : SwiftHead

    data class Module(val name: String) : SwiftHead

    data object Member : SwiftHead

    data object None : SwiftHead
}

/** The paths of the types around the type of [path], the innermost first; a path is its module plus its names. */
internal fun outerTypesOf(path: List<String>): List<List<String>> = (path.size - 1 downTo 2).map { path.subList(0, it) }
