package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.typescript

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.TSE_GLOBAL_SEGMENT
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.isHiddenOrSkippedFolder
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.ProjectListing
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.mapInParallel
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Path
import de.maibornwolff.treesitter.excavationsite.api.Declaration
import de.maibornwolff.treesitter.excavationsite.api.DeclarationType
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The global declarations of a project, by rule 3 of "A simple name" in `docs/name-resolution/typescript.md`: the
 * declarations of every script file and those of every `declare global` block, each below its file, the members of a
 * global namespace among them, read once per analysis root. A file whose text names `import`, `export`, `exports` or
 * `require` and has no `declare global` is a module and is not parsed. A global is one of its program only.
 */
internal class GlobalDeclarations private constructor(
    private val rootsByName: Map<String, List<GlobalDeclaration>>,
    private val namespacePaths: Set<Path>,
    private val declarationPaths: Set<Path>,
    private val programs: ProgramFolders
) {
    /**
     * What a global use of [qualifiedName] by the file at [usingFile] means, by "A qualified name": for each global of
     * its first name in the program of the file, the member a namespace declares, none where it declares no such member
     * (decision 16), and any other declaration itself; null when the program has no global of that name.
     */
    fun targetsOf(qualifiedName: String, usingFile: String): List<Path>? {
        val segments = qualifiedName.split(SEPARATOR)
        val program = programs.of(usingFile)
        val roots = rootsByName[segments.first()].orEmpty().filter { it.program == program }
        if (roots.isEmpty()) return null
        return roots.mapNotNull { targetBelow(it.path, segments.drop(1)) }.distinct()
    }

    private fun targetBelow(path: Path, members: List<String>): Path? {
        if (members.isEmpty() || path !in namespacePaths) return path
        val member = path + members.first()
        return if (member in declarationPaths) targetBelow(member, members.drop(1)) else null
    }

    private class GlobalDeclaration(val path: Path, val program: String, val isNamespace: Boolean, val isRoot: Boolean)

    companion object {
        private const val SEPARATOR = "."
        private val MODULE_ENDINGS = setOf("ts", "tsx", "mts", "cts", "js", "jsx", "mjs", "cjs")
        private val MODULE_SYNTAX = Regex("""\b(import|export|exports|require)\b""")
        private const val DECLARE_GLOBAL = "declare global"
        private val SKIPPED_FOLDERS = setOf("node_modules")
        private const val EXTENSION_SEPARATOR = '.'
        private const val PATH_SEPARATOR = "/"
        private val globalsByRoot = ConcurrentHashMap<String, GlobalDeclarations>()

        fun of(analysisRoot: File): GlobalDeclarations = globalsByRoot.computeIfAbsent(analysisRoot.absolutePath) { read(analysisRoot) }

        private fun read(analysisRoot: File): GlobalDeclarations {
            val listing = ProjectListing.of(analysisRoot)
            val files = listing.filesOutside { isHiddenOrSkippedFolder(it, SKIPPED_FOLDERS) }
            val programs = ProgramFolders.of(files)
            val sourceFiles = files.filter { it.last().substringAfterLast(EXTENSION_SEPARATOR, "") in MODULE_ENDINGS }
            val declarations = mapInParallel(sourceFiles) { file ->
                val program = programs.of(file.joinToString(PATH_SEPARATOR))
                val filePath = ImportedModules.logicalPathOf(listing.fileAt(file), analysisRoot)
                globalsIn(listing.fileAt(file)).map { declarationOf(it, filePath, program) }
            }.flatten()
            return GlobalDeclarations(
                rootsByName = declarations.filter { it.isRoot }.groupBy { it.path.parts.last() },
                namespacePaths = declarations.filter { it.isNamespace }.mapTo(HashSet()) { it.path },
                declarationPaths = declarations.mapTo(HashSet()) { it.path },
                programs = programs
            )
        }

        // TSE reports a namespace as a declaration of no kind, as it reports nothing else so
        private fun declarationOf(declaration: Declaration, filePath: Path, program: String): GlobalDeclaration {
            val scopes = declaration.parentPath.drop(1)
            return GlobalDeclaration(
                path = filePath + Path(scopes) + declaration.name,
                program = program,
                isNamespace = declaration.type == DeclarationType.UNKNOWN,
                isRoot = scopes.isEmpty()
            )
        }

        private fun globalsIn(file: File): List<Declaration> {
            val content = runCatching { file.readText() }.getOrNull() ?: return emptyList()
            if (MODULE_SYNTAX.containsMatchIn(content) && !content.contains(DECLARE_GLOBAL)) return emptyList()
            val result = runCatching { TreeSitterDependencies.analyze(content, ModuleLanguages.tseLanguageOf(file)) }.getOrNull()
            return result?.declarations?.filter { it.parentPath.firstOrNull() == TSE_GLOBAL_SEGMENT }.orEmpty()
        }
    }
}
