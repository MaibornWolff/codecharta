package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.model.DirectImport
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.model.Import
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.model.RelativeImport
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Path
import java.io.File

// `./myModule` imported in /path/to/file.ts resolves to /path/to/myModule, `../myModule` to /path/myModule
fun resolveRelativePath(import: Import, filePath: Path): Path {
    if (import is DirectImport) {
        return Path(import.directPath.split("/"))
    }
    var importParts = (import as RelativeImport).relativePath.split("/")
    val firstPathPart = importParts.first()
    if (firstPathPart == ".") {
        return Path(filePath.parts.dropLast(1) + importParts.drop(1))
    }
    var filePathParts = filePath.parts.dropLast(1)
    while (importParts.first() == "..") {
        importParts = importParts.drop(1)
        filePathParts = filePathParts.dropLast(1)
    }
    return Path(filePathParts + importParts)
}

fun Path.withoutFileSuffix(fileSuffix: String): Path {
    val suffixWithDot = ".$fileSuffix"
    this
        .getName()
        .endsWith(suffixWithDot, ignoreCase = true)
        .let {
            val fileNameWithoutSuffix = if (it) this.parts.last().dropLast(suffixWithDot.length) else this.parts.last()
            return Path(this.parts.dropLast(1) + fileNameWithoutSuffix)
        }
}

// Node paths have their source extension stripped, so the import paths have to match them
fun String.stripSourceFileExtension(): String {
    val extension = SOURCE_FILE_EXTENSIONS.firstOrNull { endsWith(it, ignoreCase = true) } ?: return this
    return dropLast(extension.length)
}

private val SOURCE_FILE_EXTENSIONS = listOf(".vue", ".tsx", ".jsx", ".mts", ".cts", ".mjs", ".cjs", ".ts", ".js")

fun toRelativePath(absolutePath: File, analysisRoot: File, stripExtension: Boolean = false): Path {
    val relativePath = makeRelativeToAnalysisRoot(absolutePath.canonicalFile, analysisRoot.canonicalFile)
    val finalPath = if (stripExtension) relativePath.stripSourceFileExtension() else relativePath
    return Path(finalPath.split("/").filter { it.isNotEmpty() })
}

private fun makeRelativeToAnalysisRoot(absolutePath: File, analysisRoot: File): String {
    val path = absolutePath.invariantSeparatorsPath
    val root = analysisRoot.invariantSeparatorsPath.removeSuffix("/")

    return when {
        path == root -> ""
        path.startsWith("$root/") -> path.substring(root.length + 1)
        else -> path.removePrefix("/")
    }
}

private const val HIDDEN_PREFIX = "."
private const val CURRENT_FOLDER = "."
private const val PARENT_FOLDER = ".."

/** Whether lookups below the analysis root skip a folder of this name: a hidden one, or one of [skippedFolders]. */
fun isHiddenOrSkippedFolder(name: String, skippedFolders: Set<String>): Boolean = name.startsWith(HIDDEN_PREFIX) || name in skippedFolders

/** [segments] without empty and `.` segments, each `..` stepping out of the folder before it; null for a path that leaves the root. */
fun normalizedSegments(segments: List<String>): List<String>? {
    val path = ArrayDeque<String>()
    segments.filter { it.isNotEmpty() && it != CURRENT_FOLDER }.forEach { segment ->
        if (segment != PARENT_FOLDER) {
            path.addLast(segment)
        } else if (path.removeLastOrNull() == null) {
            return null
        }
    }
    return path.toList()
}

/** How many leading segments two paths share. */
fun sharedPrefixLength(first: List<String>, second: List<String>): Int = first.zip(second).takeWhile { (a, b) -> a == b }.size
