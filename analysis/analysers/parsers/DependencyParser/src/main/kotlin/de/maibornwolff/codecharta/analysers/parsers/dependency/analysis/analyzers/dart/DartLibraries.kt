package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import de.maibornwolff.treesitter.excavationsite.api.DartDeclaration
import de.maibornwolff.treesitter.excavationsite.api.DartDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.DartDirective
import de.maibornwolff.treesitter.excavationsite.api.DartDirectiveKind
import de.maibornwolff.treesitter.excavationsite.api.DartFile
import de.maibornwolff.treesitter.excavationsite.api.DartUse
import java.util.concurrent.ConcurrentHashMap

/** A top-level declaration a name can mean: the [name] declared or re-exported in [file]. */
internal data class DartLeaf(val file: List<String>, val name: String)

/** A name a library provides: the [leaf] that provides it, and the [declaration] it stands for in the end. */
private data class Provided(val leaf: DartLeaf, val declaration: DartDeclaration)

/**
 * The libraries of the Dart files of a run, by `docs/name-resolution/dart.md`: a library is a file with the parts it
 * names, and what it exports is what it declares that is not private and what its `export` directives pass on. Every
 * export namespace is worked out when the run starts, as every file of the run looks names up in them.
 */
internal class DartLibraries(
    private val files: Set<List<String>>,
    private val packages: DartPackages,
    private val factsOf: (List<String>) -> DartFile
) {
    private val ownerOfPart: Map<List<String>, List<String>> = files
        .sortedBy { it.joinToString(SEPARATOR) }
        .flatMap { library -> directivesOf(library, DartDirectiveKind.PART).flatMap { filesOf(it, library) }.map { it to library } }
        .toMap()
    private val libraries = files.sortedBy { it.joinToString(SEPARATOR) }.filter { it !in ownerOfPart }
    private val declarations: Map<List<String>, Map<String, Provided>> = libraries.associateWith { library ->
        filesOfLibrary(library)
            .flatMap { file ->
                factsOf(file).declarations.map { it.name to Provided(DartLeaf(file, it.name), it) }
            }.toMap()
    }
    private val exports = HashMap<List<String>, Map<String, Provided>>()
    private val reexports = HashMap<List<String>, Map<String, DartLeaf>>()
    private val exportsInProgress = HashSet<List<String>>()
    private val extensionsInScope = ConcurrentHashMap<List<String>, List<Provided>>()

    init {
        libraries.forEach { exportsOf(it) }
    }

    /** The re-export leaves of [file]: each name its `export` directives pass on, with what that name is in the library it comes from. */
    fun reexportsOf(file: List<String>): Map<String, DartLeaf> = reexports[file].orEmpty()

    /** The declarations [use] can mean in [file], the alternatives of a conditional import each. */
    fun meaningsOf(use: DartUse, file: List<String>): List<DartLeaf> {
        val library = libraryOf(file)
        val qualifier = use.qualifier ?: return simpleMeaningsOf(use.name, library)
        val prefixed = importsOf(library).filter { it.prefix == qualifier }
        if (prefixed.isEmpty()) return simpleMeaningsOf(qualifier, library)
        return providedBy(prefixed, use.name, library)
    }

    /** The extensions in scope in [file] that add one of [members] (decision 4). */
    fun extensionsAdding(members: Set<String>, file: List<String>): List<DartLeaf> {
        if (members.isEmpty()) return emptyList()
        return extensionsInScope
            .computeIfAbsent(libraryOf(file)) { extensionsIn(it) }
            .filter { extension -> extension.declaration.members.any { it in members } }
            .map { it.leaf }
    }

    // The library's own declarations hide what its imports provide
    private fun simpleMeaningsOf(name: String, library: List<String>): List<DartLeaf> {
        declarations[library]?.get(name)?.let { return listOf(it.leaf) }
        return providedBy(importsOf(library).filter { it.prefix == null }, name, library)
    }

    private fun providedBy(imports: List<DartDirective>, name: String, library: List<String>): List<DartLeaf> = imports
        .filter { it.combinatorsLetThrough(name) }
        .flatMap { import -> filesOf(import, library).mapNotNull { exportsOf(libraryOf(it))[name]?.leaf } }
        .distinct()

    // Its own extensions and those its imports provide, whatever their prefix
    private fun extensionsIn(library: List<String>): List<Provided> {
        val imported = importsOf(library).flatMap { import ->
            filesOf(import, library).flatMap { imported ->
                exportsOf(libraryOf(imported)).filterKeys { import.combinatorsLetThrough(it) }.values
            }
        }
        return (declarations[library].orEmpty().values + imported)
            .filter { it.declaration.kind == DartDeclarationKind.EXTENSION }
            .distinct()
    }

    private fun importsOf(library: List<String>): List<DartDirective> = directivesOf(library, DartDirectiveKind.IMPORT)

    private fun libraryOf(file: List<String>): List<String> = ownerOfPart[file] ?: file

    private fun filesOfLibrary(library: List<String>): List<List<String>> =
        listOf(library) + directivesOf(library, DartDirectiveKind.PART).flatMap { filesOf(it, library) }

    // A library that exports itself through a cycle passes on what it declares only
    private fun exportsOf(library: List<String>): Map<String, Provided> {
        exports[library]?.let { return it }
        val own = declarations[library].orEmpty().filterValues { !it.declaration.isPrivate }
        if (!exportsInProgress.add(library)) return own
        val passedOn = LinkedHashMap<String, Provided>()
        directivesOf(library, DartDirectiveKind.EXPORT).forEach { export ->
            filesOf(export, library).forEach { exported ->
                exportsOf(libraryOf(exported))
                    .filterKeys { name -> export.combinatorsLetThrough(name) && name !in own }
                    .forEach { (name, provided) -> passedOn.putIfAbsent(name, provided) }
            }
        }
        exportsInProgress.remove(library)
        reexports[library] = passedOn.mapValues { (_, provided) -> provided.leaf }
        val reexportLeaves = passedOn.mapValues { (name, provided) -> provided.copy(leaf = DartLeaf(library, name)) }
        return (own + reexportLeaves).also { exports[library] = it }
    }

    private fun directivesOf(file: List<String>, kind: DartDirectiveKind): List<DartDirective> =
        factsOf(file).directives.filter { it.kind == kind }

    private fun filesOf(directive: DartDirective, writingFile: List<String>): List<List<String>> =
        directive.uris.mapNotNull { packages.fileOf(it, writingFile, files) }.distinct()

    companion object {
        private const val SEPARATOR = "/"
    }
}
