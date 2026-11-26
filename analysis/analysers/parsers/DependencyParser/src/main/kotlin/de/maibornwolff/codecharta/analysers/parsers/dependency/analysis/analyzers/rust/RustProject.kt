package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.rust

import de.maibornwolff.codecharta.analysers.analyserinterface.scan.TestFileDetector
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.isHiddenOrSkippedFolder
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.ProjectListing
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.readInParallel
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.common.splitNameToParts
import de.maibornwolff.treesitter.excavationsite.api.RustModule
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The crates and the module tree of the Rust files of a run, read once: every Rust file of the run asks for them. A
 * file is its path below the analysis root in segments.
 */
internal class RustProject private constructor(
    rustFiles: Set<List<String>>,
    val crates: RustCrates,
    val includesTests: Boolean,
    private val sourceOf: (List<String>) -> String
) {
    private val facts = ConcurrentHashMap<List<String>, RustModule>()

    // The tree reads every file one after the other, while the other files of the run wait for it
    init {
        readInParallel(rustFiles) { factsOf(it) }
    }

    val tree = RustModuleTree(crates, rustFiles, includesTests, ::factsOf)

    /** What a file declares and writes, read once. */
    fun factsOf(file: List<String>): RustModule = facts.computeIfAbsent(file) { TreeSitterDependencies.rustModule(sourceOf(it)) }

    companion object {
        private val projectsByRun = ConcurrentHashMap<Pair<String, Set<String>>, RustProject>()
        private const val RUST_SUFFIX = ".rs"
        private const val CURRENT_FOLDER = "."
        private val SKIPPED_FOLDERS = setOf("target", "node_modules")

        /** The project of a run over [analysisRoot]; [analysedFiles] empty means every file below the root. */
        fun of(analysisRoot: File, analysedFiles: Set<String>): RustProject = projectsByRun.computeIfAbsent(
            analysisRoot.absolutePath to analysedFiles
        ) {
            val rustFiles = analysedFiles
                .ifEmpty {
                    filesBelow(
                        analysisRoot
                    )
                }.filter { it.endsWith(RUST_SUFFIX) }
                .mapTo(HashSet()) { segmentsOf(it) }
            RustProject(rustFiles, RustCrates(analysisRoot, rustFiles), includesTests(analysisRoot, analysedFiles)) { file ->
                analysisRoot.resolve(file.joinToString(File.separator)).readText()
            }
        }

        /** A file analysed without a root: a module tree of its own, without `Cargo.toml`. */
        fun ofSingleFile(file: List<String>, content: String): RustProject {
            val rustFiles = setOf(file).filterTo(HashSet()) { it.isNotEmpty() }
            return RustProject(rustFiles, RustCrates(null, rustFiles), includesTests = true) { content }
        }

        // Decision 6: only the scanner knows whether the run includes tests, so a run that analyses a Rust file in a
        // test folder counts as one that does (Christian chose this over a field of the shared file info)
        private fun includesTests(analysisRoot: File, analysedFiles: Set<String>): Boolean {
            if (analysedFiles.isEmpty()) return true
            val testFiles = TestFileDetector(analysisRoot)
            return analysedFiles.any { it.endsWith(RUST_SUFFIX) && testFiles.isTestFile(File(analysisRoot, it)) }
        }

        fun segmentsOf(physicalPath: String): List<String> = splitNameToParts(physicalPath).filter { it != CURRENT_FOLDER }

        private fun filesBelow(analysisRoot: File): Set<String> = ProjectListing.of(analysisRoot).filePathsOutside {
            isHiddenOrSkippedFolder(it, SKIPPED_FOLDERS)
        }
    }
}
