package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.SwiftFile
import de.maibornwolff.treesitter.excavationsite.api.SwiftUse

/**
 * What one declaration, nested type, extension or the top-level code of a file contributes to the leaf of [path]: its
 * uses, read in [scope], and [declaringKind], the kind its inheritance clause is read for.
 */
internal data class SwiftPiece(
    val path: List<String>,
    val kind: SwiftDeclarationKind,
    val uses: List<SwiftUse>,
    val scope: SwiftScope,
    val declaringKind: SwiftDeclarationKind = kind,
    val isFilePrivate: Boolean = false,
    val isPart: Boolean = false,
    val isScript: Boolean = false
)

/** The pieces of one Swift file (declarations and extensions of `swift.md`, decision 7 for top-level code). */
internal class SwiftPieces(private val file: List<String>, private val module: String, private val index: SwiftIndex) {
    fun of(facts: SwiftFile): List<SwiftPiece> {
        val (extensions, declarations) = facts.declarations.partition { it.kind == SwiftDeclarationKind.EXTENSION }
        return declarations.flatMap { typePieces(listOf(module, it.name), it, emptyList(), it.isFilePrivate) } +
            extensions.flatMap { extensionPieces(it) } +
            listOfNotNull(facts.script?.let { scriptPiece(it) })
    }

    private fun typePieces(
        path: List<String>,
        declaration: SwiftDeclaration,
        outer: List<List<String>>,
        isFilePrivate: Boolean
    ): List<SwiftPiece> {
        val enclosing = if (declaration.kind.isType()) listOf(path) + outer else outer
        val piece = SwiftPiece(path, declaration.kind, declaration.uses, scopeOf(enclosing), isFilePrivate = isFilePrivate)
        return listOf(piece) + nestedPieces(path, declaration, listOf(path) + outer, isFilePrivate)
    }

    private fun nestedPieces(path: List<String>, declaration: SwiftDeclaration, enclosing: List<List<String>>, isFilePrivate: Boolean) =
        declaration.nestedTypes.flatMap { nested ->
            typePieces(path + nested.name, nested, enclosing, isFilePrivate || nested.isFilePrivate)
        }

    // In the type's own file an extension belongs to the type, in another it is a part of it, and an extension of a
    // library type is a declaration named as written (extensions 1 to 3)
    private fun extensionPieces(extension: SwiftDeclaration): List<SwiftPiece> {
        val extended = index.extendedTypeOf(file, extension)
            ?: return typePieces(
                listOf(module) + extension.extendedType,
                extension.copy(kind = SwiftDeclarationKind.CLASS),
                emptyList(),
                false
            )
        val enclosing = outerTypesOf(extended.path)
        val piece = SwiftPiece(
            path = extended.path,
            kind = extended.kind,
            uses = extension.uses,
            scope = scopeOf(listOf(extended.path) + enclosing),
            declaringKind = SwiftDeclarationKind.EXTENSION,
            isFilePrivate = extended.file == file && extended.isFilePrivate,
            isPart = extended.file != file
        )
        return listOf(piece) + nestedPieces(extended.path, extension, listOf(extended.path) + enclosing, extension.isFilePrivate)
    }

    private fun scriptPiece(uses: List<SwiftUse>): SwiftPiece {
        val path = listOf(module, file.last().removeSuffix(SWIFT_SUFFIX) + SCRIPT_SUFFIX)
        return SwiftPiece(path, SwiftDeclarationKind.FUNCTION, uses, scopeOf(emptyList()), isFilePrivate = true, isScript = true)
    }

    private fun scopeOf(enclosingTypes: List<List<String>>) = SwiftScope(file, module, enclosingTypes)

    private companion object {
        const val SCRIPT_SUFFIX = ".script"
        private const val SWIFT_SUFFIX = ".swift"
    }
}
