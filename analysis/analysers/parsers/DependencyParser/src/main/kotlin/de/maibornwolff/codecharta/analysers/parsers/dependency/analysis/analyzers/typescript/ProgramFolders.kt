package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.typescript

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * The program a file belongs to, by "Programs" of `docs/name-resolution/typescript.md`: the folder of the nearest
 * `tsconfig.json` or `jsconfig.json` at or above the file below the analysis root, the root itself for a file with none.
 */
internal class ProgramFolders(private val configFolders: Set<String>) {
    private val programByFolder = ConcurrentHashMap<String, String>()

    /** The program folder of the file at [filePath], a path below the analysis root. */
    fun of(filePath: String): String = programOfFolder(File(filePath).invariantSeparatorsPath.substringBeforeLast(SEPARATOR, ROOT))

    private fun programOfFolder(folder: String): String = programByFolder.computeIfAbsent(folder) {
        generateSequence(folder) { it.takeIf { it != ROOT }?.substringBeforeLast(SEPARATOR, ROOT) }
            .firstOrNull { it in configFolders } ?: ROOT
    }

    companion object {
        private const val SEPARATOR = "/"
        private const val ROOT = ""
        private val CONFIG_FILES = setOf("tsconfig.json", "jsconfig.json")

        /** The program folders of the files [paths] lists, each as its path below the analysis root in segments. */
        fun of(paths: List<List<String>>): ProgramFolders =
            ProgramFolders(paths.filter { it.last() in CONFIG_FILES }.mapTo(HashSet()) { it.dropLast(1).joinToString(SEPARATOR) })
    }
}
