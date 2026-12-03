package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils.normalizedSegments
import de.maibornwolff.codecharta.util.Logger
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.File
import java.net.URI

/**
 * The `lib` folders `pub` resolves the dependencies of one package to, by "URIs" of `docs/name-resolution/dart.md`: a
 * `package_config.json` lists every package, the `path` declarations of the package only some. A folder is its path
 * below the analysis root in segments; null stands for a package outside of it.
 */
internal class PubResolution(private val libFolders: Map<String, List<String>?>, private val listsEveryPackage: Boolean) {
    /** The `lib` folder of [name], none for a package outside the analysis root; null when the resolution does not say. */
    fun libFoldersOf(name: String): List<List<String>>? = when {
        name in libFolders -> listOfNotNull(libFolders[name])
        listsEveryPackage -> emptyList()
        else -> null
    }

    companion object {
        private const val SEPARATOR = "/"
        private const val LIB_FOLDER = "lib"
        private const val DEFAULT_PACKAGE_URI = "lib/"
        private const val TOOL_FOLDER = ".dart_tool"
        private const val PACKAGE_CONFIG = "package_config.json"
        private const val PUBSPEC_OVERRIDES = "pubspec_overrides.yaml"
        private const val OVERRIDES = "dependency_overrides"
        private const val PATH = "path"
        private val DEPENDENCY_SECTIONS = listOf(OVERRIDES, "dependencies", "dev_dependencies")

        /** The resolution of the package in [packageFolder] with its parsed [pubspec]; [readText] is null for no file. */
        fun of(packageFolder: List<String>, pubspec: Map<*, *>, readText: (List<String>) -> String?): PubResolution =
            packageConfigOf(packageFolder, readText) ?: declaredPathsOf(packageFolder, pubspec, readText)

        fun readYaml(file: List<String>, readText: (List<String>) -> String?): Map<*, *>? = try {
            readText(file)?.let { Yaml(SafeConstructor(LoaderOptions())).load<Any?>(it) as? Map<*, *> }
        } catch (e: Exception) {
            Logger.warn(e) { "Failed to read ${file.joinToString(SEPARATOR)}, skipping it" }
            null
        }

        // The package config of the package or of the nearest folder above it, as a workspace shares one
        private fun packageConfigOf(packageFolder: List<String>, readText: (List<String>) -> String?): PubResolution? =
            (packageFolder.size downTo 0).firstNotNullOfOrNull { depth ->
                val toolFolder = packageFolder.take(depth) + TOOL_FOLDER
                readText(toolFolder + PACKAGE_CONFIG)?.let { packageConfigFrom(toolFolder, it) }
            }

        private fun packageConfigFrom(toolFolder: List<String>, json: String): PubResolution? = try {
            val libFolders = JsonParser
                .parseString(json)
                .asJsonObject
                .getAsJsonArray("packages")
                .map { it.asJsonObject }
                .associate { entry -> entry.get("name").asString to libFolderOf(toolFolder, entry) }
            PubResolution(libFolders, listsEveryPackage = true)
        } catch (e: Exception) {
            Logger.warn(e) { "Failed to read ${(toolFolder + PACKAGE_CONFIG).joinToString(SEPARATOR)}, skipping it" }
            null
        }

        // A root URI with a scheme, such as a `file:` URI into the pub cache, lies outside the analysis root
        private fun libFolderOf(toolFolder: List<String>, entry: JsonObject): List<String>? {
            val rootUri = URI(entry.get("rootUri").asString)
            if (rootUri.isAbsolute) return null
            val packageUri = entry.get("packageUri")?.asString ?: DEFAULT_PACKAGE_URI
            return normalizedSegments(toolFolder + rootUri.path.split(SEPARATOR) + URI(packageUri).path.split(SEPARATOR))
        }

        // The first section that names a package decides: a `path` there means that folder, anything else says nothing
        private fun declaredPathsOf(packageFolder: List<String>, pubspec: Map<*, *>, readText: (List<String>) -> String?): PubResolution {
            val overrides = readYaml(packageFolder + PUBSPEC_OVERRIDES, readText)
            val sections = listOfNotNull(overrides?.get(OVERRIDES)) + DEPENDENCY_SECTIONS.mapNotNull { pubspec[it] }
            val firstSources = LinkedHashMap<String, Any?>()
            sections.filterIsInstance<Map<*, *>>().forEach { section ->
                section.forEach { (name, source) -> if (name.toString() !in firstSources) firstSources[name.toString()] = source }
            }
            val libFolders = firstSources.mapNotNull { (name, source) ->
                ((source as? Map<*, *>)?.get(PATH) as? String)?.let { path -> name to pathLibFolderOf(packageFolder, path) }
            }
            return PubResolution(libFolders.toMap(), listsEveryPackage = false)
        }

        private fun pathLibFolderOf(packageFolder: List<String>, path: String): List<String>? {
            if (File(path).isAbsolute || path.startsWith(SEPARATOR)) return null
            return normalizedSegments(packageFolder + path.split(SEPARATOR))?.plus(LIB_FOLDER)
        }
    }
}
