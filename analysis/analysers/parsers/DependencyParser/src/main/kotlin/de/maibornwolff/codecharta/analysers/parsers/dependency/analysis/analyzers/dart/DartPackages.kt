package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.normalizedSegments
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.sharedPrefixLength

/**
 * The files a URI of a Dart directive means, by "URIs" of `docs/name-resolution/dart.md`: a `package:` URI the `lib`
 * folder of the package of that name, a relative URI the folder of the file that writes it. A file is its path below
 * the analysis root in segments.
 */
internal class DartPackages(
    private val foldersByName: Map<String, List<List<String>>>,
    private val resolutionsByFolder: Map<List<String>, PubResolution> = emptyMap()
) {
    /** The project file [uri] means, written in [writingFile]; null for a platform library, another package or no file. */
    fun fileOf(uri: String, writingFile: List<String>, files: Set<List<String>>): List<String>? {
        val path = when {
            uri.startsWith(PACKAGE_SCHEME) -> packageFileOf(uri.removePrefix(PACKAGE_SCHEME), writingFile, files)
            SCHEME.containsMatchIn(uri) -> null
            else -> normalizedSegments(writingFile.dropLast(1) + uri.split(SEPARATOR))
        }
        return path?.takeIf { it in files }
    }

    private fun packageFileOf(packageUri: String, writingFile: List<String>, files: Set<List<String>>): List<String>? {
        val name = packageUri.substringBefore(SEPARATOR)
        val pathInLib = packageUri.substringAfter(SEPARATOR, "").split(SEPARATOR)
        val libFolders = resolutionOf(writingFile)?.libFoldersOf(name) ?: nearestLibFolders(name, writingFile)
        return libFolders.map { it + pathInLib }.firstOrNull { it in files }
    }

    // The package of the writing file is the one of the nearest pubspec.yaml above it
    private fun resolutionOf(writingFile: List<String>): PubResolution? = resolutionsByFolder
        .filterKeys { folder -> writingFile.size > folder.size && writingFile.take(folder.size) == folder }
        .maxByOrNull { (folder, _) -> folder.size }
        ?.value

    // Of several packages of that name, the one that shares the longest folder path with the writing file
    private fun nearestLibFolders(name: String, writingFile: List<String>): List<List<String>> = foldersByName[name]
        .orEmpty()
        .sortedByDescending { folder -> sharedPrefixLength(folder, writingFile) }
        .map { folder -> folder + LIB_FOLDER }

    companion object {
        const val PUBSPEC = "pubspec.yaml"
        private const val PACKAGE_SCHEME = "package:"
        private const val LIB_FOLDER = "lib"
        private const val SEPARATOR = "/"
        private const val NAME = "name"
        private val SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

        /**
         * The packages of the given `pubspec.yaml` files, each by the name it declares, with how `pub` resolves its
         * dependencies; [readText] reads a file, null for one that is not there.
         */
        fun of(pubspecs: List<List<String>>, readText: (List<String>) -> String?): DartPackages {
            val pubspecsByFolder = pubspecs.mapNotNull { pubspec ->
                PubResolution.readYaml(pubspec, readText)?.let { pubspec.dropLast(1) to it }
            }
            val foldersByName = pubspecsByFolder.mapNotNull { (folder, pubspec) -> pubspec[NAME]?.let { it.toString() to folder } }
            return DartPackages(
                foldersByName.groupBy({ it.first }, { it.second }),
                pubspecsByFolder.associate { (folder, pubspec) -> folder to PubResolution.of(folder, pubspec, readText) }
            )
        }
    }
}
