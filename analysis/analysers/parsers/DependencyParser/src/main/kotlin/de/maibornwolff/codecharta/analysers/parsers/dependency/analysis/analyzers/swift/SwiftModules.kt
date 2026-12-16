package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

/**
 * Which module each file of a run belongs to (modules 1 and 2 of `swift.md`): the target of a `Package.swift` whose
 * folder holds it, the deepest of several, else the module named after the analysis root or, below a `Tests` folder,
 * its test module.
 */
internal class SwiftModules private constructor(private val folders: List<ModuleFolder>, private val rootModule: String) {
    private data class ModuleFolder(val module: String, val folder: List<String>)

    private val testModule = rootModule + TEST_MODULE_SUFFIX

    val names: Set<String> = folders.mapTo(HashSet()) { it.module } + rootModule

    fun moduleOf(file: List<String>): String = folders
        .filter { file.size > it.folder.size && file.subList(0, it.folder.size) == it.folder }
        .maxByOrNull { it.folder.size }
        ?.module ?: fallbackModuleOf(file)

    /** The module [module] sees as if imported: the module of the analysis root for its test module (modules 2). */
    fun implicitImportOf(module: String): String? = rootModule.takeIf { module == testModule }

    // Test code is a module of its own, as an Xcode test target is, which the code it tests never sees
    private fun fallbackModuleOf(file: List<String>): String =
        if (file.dropLast(1).any { it in SwiftTargetKind.TEST.defaultParents }) testModule else rootModule

    companion object {
        private const val PATH_SEPARATOR = "/"
        private const val CURRENT_FOLDER = "."
        private val NOT_IN_IDENTIFIER = Regex("[^A-Za-z0-9_]")
        private const val IDENTIFIER_START = "_"
        private const val TEST_MODULE_SUFFIX = "Tests"

        /**
         * The modules of [manifests], each the folder of a `Package.swift` with its text; [folders] are the folders of
         * the run, which tell which default folder of a target exists.
         */
        fun of(manifests: Map<List<String>, String>, folders: Set<List<String>>, rootName: String): SwiftModules {
            val moduleFolders = manifests.flatMap { (packageFolder, manifest) ->
                SwiftManifest.targetsOf(manifest).map { target ->
                    ModuleFolder(moduleNameOf(target.name), folderOf(target, packageFolder, folders))
                }
            }
            return SwiftModules(moduleFolders, moduleNameOf(rootName))
        }

        /** A target name as the module name the code imports: each character no identifier holds written `_`. */
        fun moduleNameOf(targetName: String): String {
            val name = targetName.replace(NOT_IN_IDENTIFIER, IDENTIFIER_START)
            return if (name.firstOrNull()?.isDigit() != false) IDENTIFIER_START + name else name
        }

        private fun folderOf(target: SwiftTarget, packageFolder: List<String>, folders: Set<List<String>>): List<String> {
            target.path?.let { path ->
                return packageFolder + path.split(PATH_SEPARATOR).filter { it.isNotEmpty() && it != CURRENT_FOLDER }
            }
            val candidates = target.kind.defaultParents.map { parent -> packageFolder + parent + target.name }
            return candidates.firstOrNull { it in folders } ?: candidates.first()
        }
    }
}
