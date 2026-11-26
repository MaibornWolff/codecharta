package de.maibornwolff.codecharta.analysers.parsers.domainlanguage.processing.keywords

import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

class PathScopedKeywordProvider(private val frameworksByPath: Map<Path, Set<Framework>>) {
    private val keywordCache = ConcurrentHashMap<Framework, LanguageKeywords>()

    companion object {
        val NONE: PathScopedKeywordProvider = PathScopedKeywordProvider(emptyMap())
    }

    fun getFrameworkKeywordsForFile(filePath: Path): List<LanguageKeywords> {
        val applicableFrameworks = findApplicableFrameworks(filePath)
        return applicableFrameworks.mapNotNull { framework ->
            keywordCache.getOrPut(framework) {
                when (framework) {
                    Framework.ANGULAR -> ResourceKeywords("keywords/angular-keywords.txt")
                    Framework.REACT -> ResourceKeywords("keywords/react-keywords.txt")
                    Framework.ASPNET -> ResourceKeywords("keywords/aspnet-keywords.txt")
                    Framework.ENTITYFRAMEWORK -> ResourceKeywords("keywords/entityframework-keywords.txt")
                    Framework.FLUTTER -> ResourceKeywords("keywords/flutter-keywords.txt")
                }
            }
        }
    }

    private fun findApplicableFrameworks(filePath: Path): Set<Framework> = frameworksByPath
        .filterKeys { frameworkDir -> isFileUnderDirectory(filePath, frameworkDir) }
        .values
        .flatten()
        .toSet()

    // A run started on a relative folder finds its frameworks below that folder, and its files by absolute paths
    private fun isFileUnderDirectory(filePath: Path, directory: Path): Boolean =
        filePath.toAbsolutePath().normalize().startsWith(directory.toAbsolutePath().normalize())
}
