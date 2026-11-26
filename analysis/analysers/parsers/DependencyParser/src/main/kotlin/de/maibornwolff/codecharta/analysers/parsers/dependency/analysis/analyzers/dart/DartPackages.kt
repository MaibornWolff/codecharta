package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import de.maibornwolff.codecharta.util.Logger
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor

/**
 * The files a URI of a Dart directive means, by "URIs" of `docs/name-resolution/dart.md`: a `package:` URI the `lib`
 * folder of the package of that name, a relative URI the folder of the file that writes it. A file is its path below
 * the analysis root in segments.
 */
internal class DartPackages(private val foldersByName: Map<String, List<List<String>>>) {
    /** The project file [uri] means, written in [writingFile]; null for a platform library, another package or no file. */
    fun fileOf(uri: String, writingFile: List<String>, files: Set<List<String>>): List<String>? {
        val path = when {
            uri.startsWith(PACKAGE_SCHEME) -> packageFileOf(uri.removePrefix(PACKAGE_SCHEME), writingFile, files)
            SCHEME.containsMatchIn(uri) -> null
            else -> normalized(writingFile.dropLast(1) + uri.split(SEPARATOR))
        }
        return path?.takeIf { it in files }
    }

    // Of several packages of that name, the one that shares the longest folder path with the writing file
    private fun packageFileOf(packageUri: String, writingFile: List<String>, files: Set<List<String>>): List<String>? {
        val name = packageUri.substringBefore(SEPARATOR)
        val pathInLib = packageUri.substringAfter(SEPARATOR, "").split(SEPARATOR)
        return foldersByName[name]
            .orEmpty()
            .sortedByDescending { folder -> folder.zip(writingFile).takeWhile { (first, second) -> first == second }.size }
            .map { folder -> folder + LIB_FOLDER + pathInLib }
            .firstOrNull { it in files }
    }

    private fun normalized(segments: List<String>): List<String>? {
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

    companion object {
        const val PUBSPEC = "pubspec.yaml"
        private const val PACKAGE_SCHEME = "package:"
        private const val LIB_FOLDER = "lib"
        private const val SEPARATOR = "/"
        private const val CURRENT_FOLDER = "."
        private const val PARENT_FOLDER = ".."
        private const val NAME = "name"
        private val SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

        /** The packages of the given `pubspec.yaml` files, each by the name it declares; [readText] reads one. */
        fun of(pubspecs: List<List<String>>, readText: (List<String>) -> String): DartPackages = DartPackages(
            pubspecs
                .mapNotNull { pubspec -> nameOf(pubspec, readText)?.let { it to pubspec.dropLast(1) } }
                .groupBy({ it.first }, { it.second })
        )

        private fun nameOf(pubspec: List<String>, readText: (List<String>) -> String): String? = try {
            (Yaml(SafeConstructor(LoaderOptions())).load<Any?>(readText(pubspec)) as? Map<*, *>)?.get(NAME)?.toString()
        } catch (e: Exception) {
            Logger.warn(e) { "Failed to read the package name of ${pubspec.joinToString(SEPARATOR)}, skipping it" }
            null
        }
    }
}
