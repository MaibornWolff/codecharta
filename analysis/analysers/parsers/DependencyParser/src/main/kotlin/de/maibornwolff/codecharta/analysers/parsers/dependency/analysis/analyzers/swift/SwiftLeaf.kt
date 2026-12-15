package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind

/**
 * A declaration a name can mean: its file, its logical path (module plus names) and its kind. A library type the module
 * extends has the kind extension: a name walks through it to the types its extensions nest, but never means it.
 */
internal data class SwiftLeaf(
    val file: List<String>,
    val path: List<String>,
    val kind: SwiftDeclarationKind,
    val isFilePrivate: Boolean = false
) {
    val isType: Boolean get() = kind.isType()
    val isLibraryType: Boolean get() = kind == SwiftDeclarationKind.EXTENSION
    val canNest: Boolean get() = isType || isLibraryType
}

private val TYPE_KINDS = setOf(
    SwiftDeclarationKind.CLASS,
    SwiftDeclarationKind.STRUCT,
    SwiftDeclarationKind.ACTOR,
    SwiftDeclarationKind.ENUM,
    SwiftDeclarationKind.PROTOCOL,
    SwiftDeclarationKind.TYPE_ALIAS
)

internal fun SwiftDeclarationKind.isType(): Boolean = this in TYPE_KINDS
