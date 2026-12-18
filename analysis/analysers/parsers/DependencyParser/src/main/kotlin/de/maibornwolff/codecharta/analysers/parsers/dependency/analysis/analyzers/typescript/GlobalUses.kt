package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.typescript

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.TSE_GLOBAL_SEGMENT
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileInfo
import de.maibornwolff.treesitter.excavationsite.api.UsedType

/**
 * The uses of a name no module binding binds, which TSE marks global, by rules 3 to 5 of "A simple name" in
 * `docs/name-resolution/typescript.md`: what the globals of that name in the program of the file mean (decisions 9
 * and 16); else a global of the runtime, no use, unless the name is upper case, which stays as written for the rules
 * after.
 */
internal object GlobalUses {
    fun of(usedTypes: Set<UsedType>, fileInfo: FileInfo): Set<UsedType> = usedTypes.flatMapTo(LinkedHashSet()) { usedType ->
        if (usedType.namespacePrefix == listOf(TSE_GLOBAL_SEGMENT)) globalsOf(usedType, fileInfo) else listOf(usedType)
    }

    private fun globalsOf(usedType: UsedType, fileInfo: FileInfo): List<UsedType> {
        val targets = fileInfo.analysisRoot?.let { GlobalDeclarations.of(it).targetsOf(usedType.name, fileInfo.physicalPath) }
        if (targets != null) return targets.map { usedType.copy(name = it.withDots(), namespacePrefix = emptyList()) }
        val isUpperCase = usedType.name.firstOrNull()?.isUpperCase() == true
        return if (isUpperCase) listOf(usedType.copy(namespacePrefix = emptyList())) else emptyList()
    }
}
