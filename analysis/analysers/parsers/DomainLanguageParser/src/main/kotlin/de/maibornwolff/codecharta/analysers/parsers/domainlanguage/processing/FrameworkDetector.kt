package de.maibornwolff.codecharta.analysers.parsers.domainlanguage.processing

import de.maibornwolff.codecharta.analysers.analyserinterface.gitignore.GitignoreHandler
import de.maibornwolff.codecharta.analysers.parsers.domainlanguage.processing.keywords.Framework
import de.maibornwolff.codecharta.util.Logger
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.File
import java.nio.file.Path
import kotlin.io.path.readText

class FrameworkDetector {
    private data class Ecosystem(
        val fileKind: String,
        val matchesProjectFile: (File) -> Boolean,
        val extractReferences: (Path) -> Set<String>,
        val identifyFrameworks: (Set<String>) -> Set<Framework>
    )

    private val ecosystems = listOf(
        Ecosystem("package.json", ::isPackageJson, ::extractAllDependencies, ::identifyJavaScriptFrameworks),
        Ecosystem(".csproj", ::isCsproj, ::extractPackageReferences, ::identifyCSharpFrameworks),
        Ecosystem("pubspec.yaml", ::isPubspec, ::extractPubspecDependencies, ::identifyDartFrameworks)
    )

    // One walk for every ecosystem: the tree is walked again by FileScanner, so a walk per ecosystem on
    // top of that is the difference between two and three full traversals of a large repository.
    fun detectFrameworks(directoryPath: Path, useGitignore: Boolean = true): Map<Path, Set<Framework>> {
        val frameworksByPath = mutableMapOf<Path, Set<Framework>>()
        val root = directoryPath.toFile()
        val gitignoreHandler = if (useGitignore) GitignoreHandler(root) else null
        root
            .walkTopDown()
            .onEnter { folder -> folder == root || !isSkippedFolder(folder, gitignoreHandler) }
            .forEach { file ->
                ecosystems
                    .filter { ecosystem -> ecosystem.matchesProjectFile(file) }
                    .filterNot { gitignoreHandler?.shouldExclude(file) == true }
                    .forEach { ecosystem -> addFrameworksOf(file.toPath(), ecosystem, frameworksByPath) }
            }
        return frameworksByPath
    }

    private fun isSkippedFolder(folder: File, gitignoreHandler: GitignoreHandler?): Boolean =
        folder.name in ALWAYS_SKIPPED_FOLDERS || gitignoreHandler?.shouldExclude(folder) == true

    private fun addFrameworksOf(projectFile: Path, ecosystem: Ecosystem, frameworksByPath: MutableMap<Path, Set<Framework>>) {
        val frameworks = identifyFrameworks(projectFile, ecosystem)
        if (frameworks.isEmpty()) return
        frameworksByPath.merge(projectFile.parent, frameworks) { existing, new -> existing + new }
    }

    private fun identifyFrameworks(projectFile: Path, ecosystem: Ecosystem): Set<Framework> = try {
        ecosystem.identifyFrameworks(ecosystem.extractReferences(projectFile))
    } catch (e: Exception) {
        Logger.warn(e) { "Failed to parse ${ecosystem.fileKind} at $projectFile, skipping framework detection" }
        emptySet()
    }

    private fun isPackageJson(file: File): Boolean = file.isFile && file.name == "package.json"

    private fun isCsproj(file: File): Boolean = file.isFile && file.extension == "csproj"

    private fun isPubspec(file: File): Boolean = file.isFile && file.name == PUBSPEC

    private fun extractPackageReferences(csprojPath: Path): Set<String> {
        val csprojContent = csprojPath.readText()
        val packageReferencePattern = Regex("""<PackageReference\s+Include="([^"]+)"""")
        return packageReferencePattern
            .findAll(csprojContent)
            .map { it.groupValues[1] }
            .toSet()
    }

    private fun extractAllDependencies(packageJsonPath: Path): Set<String> {
        val packageJsonContent = packageJsonPath.readText()
        val jsonObject = Json.parseToJsonElement(packageJsonContent).jsonObject
        val dependencies = extractDependencyKeys(jsonObject, "dependencies")
        val devDependencies = extractDependencyKeys(jsonObject, "devDependencies")
        return dependencies + devDependencies
    }

    private fun extractPubspecDependencies(pubspecPath: Path): Set<String> {
        val pubspec = Yaml(SafeConstructor(LoaderOptions())).load<Any?>(pubspecPath.readText()) as? Map<*, *> ?: return emptySet()
        return PUBSPEC_DEPENDENCY_FIELDS.flatMap { field -> (pubspec[field] as? Map<*, *>)?.keys.orEmpty() }.map { it.toString() }.toSet()
    }

    private fun identifyDartFrameworks(dependencies: Set<String>) = buildSet {
        if (dependencies.any { it == FLUTTER_SDK || it.startsWith(FLUTTER_SDK_PACKAGE_PREFIX) }) {
            add(Framework.FLUTTER)
        }
    }

    private fun identifyJavaScriptFrameworks(dependencies: Set<String>) = buildSet {
        if (dependencies.contains("react")) {
            add(Framework.REACT)
        }
        if (dependencies.contains("@angular/core")) {
            add(Framework.ANGULAR)
        }
    }

    private fun identifyCSharpFrameworks(packageReferences: Set<String>) = buildSet {
        if (packageReferences.any { it.startsWith("Microsoft.AspNetCore") || it.startsWith("Microsoft.AspNet") }) {
            add(Framework.ASPNET)
        }
        if (packageReferences.any { it.startsWith("Microsoft.EntityFrameworkCore") || it.startsWith("EntityFramework") }) {
            add(Framework.ENTITYFRAMEWORK)
        }
    }

    private fun extractDependencyKeys(jsonObject: JsonObject, fieldName: String): Set<String> = jsonObject[fieldName]
        ?.jsonObject
        ?.keys
        ?: emptySet()

    companion object {
        private val ALWAYS_SKIPPED_FOLDERS = setOf(".git", "node_modules")
        private const val PUBSPEC = "pubspec.yaml"
        private val PUBSPEC_DEPENDENCY_FIELDS = listOf("dependencies", "dev_dependencies")
        private const val FLUTTER_SDK = "flutter"
        private const val FLUTTER_SDK_PACKAGE_PREFIX = "flutter_"
    }
}
