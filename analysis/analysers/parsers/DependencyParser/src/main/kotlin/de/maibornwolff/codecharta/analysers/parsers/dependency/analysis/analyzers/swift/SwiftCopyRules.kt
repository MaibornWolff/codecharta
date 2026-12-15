package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.CopyRules
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.nearestCopy

/**
 * Which file of `swift.md`: an implementation part is the target only where no declaration of its path is, and a
 * file's own declaration, its private one among them, comes before one of another file; otherwise the nearest copy.
 */
internal val swiftCopyRules = CopyRules { copies, usingFile ->
    val declarations = copies.filterNot { it.kind == SwiftAnalyzer.PART_KIND }.ifEmpty { copies }
    val ownFile = declarations.filter { it.file == usingFile }.take(1).map { it.file }
    ownFile.ifEmpty { nearestCopy.filesFor(declarations, usingFile) }
}
