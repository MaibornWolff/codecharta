package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import de.maibornwolff.treesitter.excavationsite.api.DartDeclaration
import de.maibornwolff.treesitter.excavationsite.api.DartDirective

/** A top-level declaration a name can mean: the [name] declared or re-exported in [file]. */
internal data class DartLeaf(val file: List<String>, val name: String)

/**
 * A name a library provides: the [leaf] that provides it, the [declaration] it stands for in the end, and how many
 * re-exports lie between them.
 */
internal data class Provided(val leaf: DartLeaf, val declaration: DartDeclaration, val reexports: Int = 0)

/** An `export` directive of a library with the libraries its files belong to, one per file of a conditional export. */
internal data class DartExport(val directive: DartDirective, val libraries: List<List<String>>)

/**
 * What each library exports: what it declares that is not private, and what its `export` directives pass on. Of
 * several directives that offer a name, the one with the fewest re-exports on its way to the declaration wins, then
 * the first. Libraries that export each other pass on to each other all they provide, so the namespaces are worked
 * out as the fixed point of passing on, which does not depend on the order of the files.
 */
internal class DartExports(
    private val libraries: List<List<String>>,
    private val publicDeclarationsOf: (List<String>) -> Map<String, Provided>,
    private val exportsOf: (List<String>) -> List<DartExport>
) {
    private val namespaces: Map<List<String>, Namespace> = fixedPoint()

    /** What [library] provides to a library that imports it. */
    fun namespaceOf(library: List<String>): Map<String, Provided> = namespaces[library]?.provided.orEmpty()

    /** The names [library] passes on, each with the leaves that provide it in the libraries it comes from. */
    fun reexportsOf(library: List<String>): Map<String, List<DartLeaf>> = namespaces[library]?.passedOn.orEmpty()

    private data class Namespace(val provided: Map<String, Provided>, val passedOn: Map<String, List<DartLeaf>>)

    private fun fixedPoint(): Map<List<String>, Namespace> {
        var current = libraries.associateWith { Namespace(publicDeclarationsOf(it), emptyMap()) }
        while (true) {
            val next = libraries.associateWith { namespaceFrom(it, current) }
            if (next == current) return current
            current = next
        }
    }

    private fun namespaceFrom(library: List<String>, current: Map<List<String>, Namespace>): Namespace {
        val own = publicDeclarationsOf(library)
        val passedOn = LinkedHashMap<String, List<Provided>>()
        exportsOf(library).forEach { export ->
            offeredBy(export, current)
                .filterKeys { name -> name !in own }
                .forEach { (name, providers) -> passedOn.merge(name, providers) { earlier, later -> nearer(earlier, later) } }
        }
        val reexportLeaves = passedOn.mapValues { (name, providers) ->
            providers.first().copy(leaf = DartLeaf(library, name), reexports = reexportsOn(providers) + 1)
        }
        return Namespace(own + reexportLeaves, passedOn.mapValues { (_, providers) -> providers.map { it.leaf } })
    }

    private fun nearer(earlier: List<Provided>, later: List<Provided>): List<Provided> =
        if (reexportsOn(later) < reexportsOn(earlier)) later else earlier

    private fun reexportsOn(providers: List<Provided>): Int = providers.minOf { it.reexports }

    // Every file of a conditional export is an alternative, so a name offers the providers of all of them (decision 3)
    private fun offeredBy(export: DartExport, current: Map<List<String>, Namespace>): Map<String, List<Provided>> = export.libraries
        .flatMap { exported -> current[exported]?.provided.orEmpty().entries }
        .filter { (name, _) -> export.directive.combinatorsLetThrough(name) }
        .groupBy({ it.key }, { it.value })
        .mapValues { (_, providers) -> providers.distinct() }
}
