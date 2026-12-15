package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.isHiddenOrSkippedFolder
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.ProjectListing
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.readInParallel
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.splitNameToParts
import de.maibornwolff.treesitter.excavationsite.api.SwiftFile
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** The Swift files of a run with their modules and declarations, read once: every Swift file of the run asks for them. */
internal class SwiftProject private constructor(
    swiftFiles: Set<List<String>>,
    val modules: SwiftModules,
    private val sourceOf: (List<String>) -> String
) {
    private val facts = ConcurrentHashMap<List<String>, SwiftFile>()

    init {
        readInParallel(swiftFiles) { factsOf(it) }
    }

    val index = SwiftIndex(swiftFiles.sortedBy { it.joinToString(SEPARATOR) }, modules, ::factsOf)

    /** What a file imports and declares, read once. */
    fun factsOf(file: List<String>): SwiftFile = facts.computeIfAbsent(file) { TreeSitterDependencies.swiftFile(sourceOf(it)) }

    companion object {
        private val projectsByRun = ConcurrentHashMap<Pair<String, Set<String>>, SwiftProject>()
        private const val SWIFT_SUFFIX = ".swift"
        private const val SEPARATOR = "/"
        private const val CURRENT_FOLDER = "."
        private val SKIPPED_FOLDERS = setOf(".build", "build", "DerivedData", "Pods", "Carthage")

        /** The project of a run over [analysisRoot]; [analysedFiles] empty means every file below the root. */
        fun of(analysisRoot: File, analysedFiles: Set<String>): SwiftProject = projectsByRun.computeIfAbsent(
            analysisRoot.absolutePath to analysedFiles
        ) {
            val listing = ProjectListing.of(analysisRoot)
            val isSkipped = { folder: String -> isHiddenOrSkippedFolder(folder, SKIPPED_FOLDERS) }
            val swiftFiles = analysedFiles
                .ifEmpty { listing.filePathsOutside(isSkipped) }
                .filter { it.endsWith(SWIFT_SUFFIX) }
                .mapTo(HashSet()) { segmentsOf(it) }
                .filterTo(HashSet()) { !SwiftManifest.isManifest(it.last()) }
            val manifests = listing
                .filesOutside(isSkipped)
                .filter { it.last() == SwiftManifest.FILE_NAME }
                .associate { it.dropLast(1) to listing.fileAt(it).readText() }
            val modules = SwiftModules.of(manifests, listing.foldersOutside(isSkipped).toSet(), analysisRoot.absoluteFile.normalize().name)
            SwiftProject(swiftFiles, modules) { file -> listing.fileAt(file).readText() }
        }

        /** A file analysed without a root: a module of its own, without packages. */
        fun ofSingleFile(file: List<String>, content: String): SwiftProject =
            SwiftProject(setOf(file), SwiftModules.of(emptyMap(), emptySet(), file.dropLast(1).lastOrNull() ?: file.last())) { content }

        fun segmentsOf(physicalPath: String): List<String> = splitNameToParts(physicalPath).filter { it != CURRENT_FOLDER }
    }
}
