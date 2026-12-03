package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.LanguageAnalyzer
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.withoutFileSuffix
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.toTypeOfUsage
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileInfo
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileReport
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Node
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.NodeType
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Path
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Type
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.TypeOfUsage
import de.maibornwolff.treesitter.excavationsite.api.DartDeclaration
import de.maibornwolff.treesitter.excavationsite.api.DartDeclarationKind
import de.maibornwolff.treesitter.excavationsite.api.DartUse

/**
 * The top-level declarations of a Dart file at its file path (`docs/name-resolution/dart.md`), each use written as the
 * exact path of what the lookup finds for it, which [DartNameRules] takes only as written; and a re-export leaf for
 * every name its `export` directives pass on (decision 2).
 */
class DartAnalyzer(private val fileInfo: FileInfo) : LanguageAnalyzer {
    private val file = DartProject.segmentsOf(fileInfo.physicalPath)
    private val project by lazy {
        fileInfo.analysisRoot?.let { DartProject.of(it, fileInfo.analysedFiles) } ?: DartProject.ofSingleFile(file, fileInfo.content)
    }

    override fun analyze(): FileReport {
        val declarations = project.factsOf(file).declarations.groupBy { it.name }.map { (name, sameName) ->
            declarationNode(name, sameName)
        }
        val reexports = project.libraries.reexportsOf(file).map { (name, targets) ->
            node(name, NodeType.REEXPORT, targets.mapTo(HashSet()) { typeOf(it, TypeOfUsage.USAGE) })
        }
        return FileReport(declarations + reexports)
    }

    // A getter and a setter of one name are one declaration
    private fun declarationNode(name: String, sameName: List<DartDeclaration>): Node {
        val meanings = sameName.flatMap { it.uses }.map { use -> use to project.libraries.meaningsOf(use, file) }
        val uses = meanings.flatMap { (use, leaves) -> leaves.map { typeOf(it, use.usage.toTypeOfUsage()) } }
        val members = sameName.flatMapTo(HashSet()) { it.selectedMembers } + membersOfThis(meanings)
        val extensions = project.libraries.extensionsAdding(members, file).map { typeOf(it, TypeOfUsage.USAGE) }
        return node(name, nodeTypeOf(sameName.first().kind), (uses + extensions).toSet())
    }

    // A simple name no scope binds is a member of `this`, which an extension may add (decision 4)
    private fun membersOfThis(meanings: List<Pair<DartUse, List<DartLeaf>>>): Set<String> =
        meanings.filter { (use, leaves) -> use.qualifier == null && leaves.isEmpty() }.mapTo(HashSet()) { (use, _) -> use.name }

    private fun typeOf(leaf: DartLeaf, usage: TypeOfUsage): Type = Type.simple(pathOf(leaf.file, leaf.name).withDots(), usage)

    private fun node(name: String, nodeType: NodeType, usedTypes: Set<Type>) = Node(
        pathWithName = pathOf(file, name),
        physicalPath = fileInfo.physicalPath,
        language = fileInfo.language,
        nodeType = nodeType,
        dependencies = emptySet(),
        usedTypes = usedTypes
    )

    private fun nodeTypeOf(kind: DartDeclarationKind): NodeType = when (kind) {
        DartDeclarationKind.CLASS,
        DartDeclarationKind.MIXIN,
        DartDeclarationKind.EXTENSION,
        DartDeclarationKind.TYPE_ALIAS -> NodeType.CLASS
        DartDeclarationKind.INTERFACE -> NodeType.INTERFACE
        DartDeclarationKind.EXTENSION_TYPE -> NodeType.VALUECLASS
        DartDeclarationKind.ENUM -> NodeType.ENUM
        DartDeclarationKind.FUNCTION -> NodeType.FUNCTION
        DartDeclarationKind.VARIABLE -> NodeType.VARIABLE
    }

    companion object {
        private const val DART_SUFFIX = "dart"

        private fun pathOf(file: List<String>, name: String): Path = Path(Path(file).withoutFileSuffix(DART_SUFFIX).parts + name)
    }
}
