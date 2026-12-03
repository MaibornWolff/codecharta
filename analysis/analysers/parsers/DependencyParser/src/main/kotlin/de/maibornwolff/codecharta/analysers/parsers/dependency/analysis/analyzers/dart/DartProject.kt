package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.isHiddenOrSkippedFolder
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.ProjectListing
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.readInParallel
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.splitNameToParts
import de.maibornwolff.treesitter.excavationsite.api.DartFile
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** The Dart files of a run with their packages and libraries, read once: every Dart file of the run asks for them. */
internal class DartProject private constructor(
    dartFiles: Set<List<String>>,
    packages: DartPackages,
    private val sourceOf: (List<String>) -> String
) {
    private val facts = ConcurrentHashMap<List<String>, DartFile>()

    init {
        readInParallel(dartFiles) { factsOf(it) }
    }

    val libraries = DartLibraries(dartFiles, packages, ::factsOf)

    /** What a file directs and declares, read once. */
    fun factsOf(file: List<String>): DartFile = facts.computeIfAbsent(file) { TreeSitterDependencies.dartFile(sourceOf(it)) }

    companion object {
        private val projectsByRun = ConcurrentHashMap<Pair<String, Set<String>>, DartProject>()
        private const val DART_SUFFIX = ".dart"
        private const val CURRENT_FOLDER = "."
        private val SKIPPED_FOLDERS = setOf("build", "node_modules")

        /** The project of a run over [analysisRoot]; [analysedFiles] empty means every file below the root. */
        fun of(analysisRoot: File, analysedFiles: Set<String>): DartProject = projectsByRun.computeIfAbsent(
            analysisRoot.absolutePath to analysedFiles
        ) {
            val listing = ProjectListing.of(analysisRoot)
            val dartFiles = analysedFiles
                .ifEmpty { listing.filePathsOutside { isHiddenOrSkippedFolder(it, SKIPPED_FOLDERS) } }
                .filter { it.endsWith(DART_SUFFIX) }
                .mapTo(HashSet()) { segmentsOf(it) }
            val pubspecs = listing
                .filesOutside {
                    isHiddenOrSkippedFolder(
                        it,
                        SKIPPED_FOLDERS
                    )
                }.filter { it.last() == DartPackages.PUBSPEC }
            val readText = { file: List<String> -> listing.fileAt(file).readText() }
            val readTextIfThere = { file: List<String> -> listing.fileAt(file).takeIf { it.isFile }?.readText() }
            DartProject(dartFiles, DartPackages.of(pubspecs, readTextIfThere), readText)
        }

        /** A file analysed without a root: a library of its own, without packages. */
        fun ofSingleFile(file: List<String>, content: String): DartProject = DartProject(setOf(file), DartPackages(emptyMap())) { content }

        fun segmentsOf(physicalPath: String): List<String> = splitNameToParts(physicalPath).filter { it != CURRENT_FOLDER }
    }
}
