package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.LanguageAnalyzer
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.toTypeOfUsage
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileInfo
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FilePath
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileReport
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Node
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.NodeType
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Path
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Type
import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.SwiftUse

/**
 * The declarations of a Swift file at their logical paths, module plus names (`docs/name-resolution/swift.md`), each use
 * written as the exact path of what the lookup finds for it, which [SwiftNameRules] takes only as written. An extension
 * in another file than its type is an implementation part of the type; a manifest declares nothing.
 */
class SwiftAnalyzer(private val fileInfo: FileInfo) : LanguageAnalyzer {
    private val file = SwiftProject.segmentsOf(fileInfo.physicalPath)
    private val project by lazy {
        fileInfo.analysisRoot?.let { SwiftProject.of(it, fileInfo.analysedFiles) } ?: SwiftProject.ofSingleFile(file, fileInfo.content)
    }

    override fun analyze(): FileReport {
        if (SwiftManifest.isManifest(file.last())) return FileReport(emptyList())
        val pieces = SwiftPieces(file, project.modules.moduleOf(file), project.index).of(project.factsOf(file))
        return FileReport(pieces.groupBy { it.path to it.isPart }.values.map { nodeOf(it) })
    }

    // `#if` branches and the extensions in the type's own file add to one leaf
    private fun nodeOf(pieces: List<SwiftPiece>): Node {
        val first = pieces.first()
        val ownPath = if (first.isPart) listOf(Type.simple(first.path.joinToString(SEPARATOR))) else emptyList()
        return Node(
            pathWithName = Path(first.path),
            physicalPath = fileInfo.physicalPath,
            nodeType = if (first.isScript) NodeType.SCRIPT else nodeTypeOf(first.kind),
            language = fileInfo.language,
            dependencies = emptySet(),
            usedTypes = (ownPath + pieces.flatMap { usesOf(it) }).toSet(),
            isFileScoped = first.isFilePrivate || first.isPart,
            isImplementationPart = first.isPart,
            kind = if (first.isPart) PART_KIND else null
        )
    }

    private fun usesOf(piece: SwiftPiece): List<Type> = piece.uses.flatMap { use ->
        if (use.isMember) memberUsesOf(use, piece) else namedUsesOf(use, piece)
    }

    private fun namedUsesOf(use: SwiftUse, piece: SwiftPiece): List<Type> = project.index.meaningsOf(use, piece.scope).map { leaf ->
        Type.simple(leaf.path.joinToString(SEPARATOR), project.index.usageOf(use, leaf, piece.declaringKind).toTypeOfUsage())
    }

    // Extensions of one library type in several files are copies of one path, so the use names the files that add it
    private fun memberUsesOf(use: SwiftUse, piece: SwiftPiece): List<Type> = project.index
        .extensionsAdding(use, piece.scope)
        .filterNot { it.path == piece.path && it.file == file }
        .groupBy({ it.path.joinToString(SEPARATOR) }, { FilePath(it.file) })
        .map { (path, files) -> Type.simple(path).copy(files = files.toSet()) }

    private fun nodeTypeOf(kind: SwiftDeclarationKind): NodeType = when (kind) {
        SwiftDeclarationKind.CLASS,
        SwiftDeclarationKind.STRUCT,
        SwiftDeclarationKind.ACTOR,
        SwiftDeclarationKind.TYPE_ALIAS,
        SwiftDeclarationKind.EXTENSION -> NodeType.CLASS
        SwiftDeclarationKind.PROTOCOL -> NodeType.INTERFACE
        SwiftDeclarationKind.ENUM -> NodeType.ENUM
        SwiftDeclarationKind.FUNCTION, SwiftDeclarationKind.MACRO -> NodeType.FUNCTION
        SwiftDeclarationKind.VARIABLE -> NodeType.VARIABLE
    }

    companion object {
        /** The `Node.kind` of an implementation part, which [swiftCopyRules] tells from a declaration by it. */
        const val PART_KIND = "part"
        private const val SEPARATOR = "."
    }
}
