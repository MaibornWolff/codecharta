package de.maibornwolff.treesitter.excavationsite.shared.infrastructure.ffm

import java.lang.foreign.Arena
import java.lang.foreign.SymbolLookup

/**
 * Loads the native libraries bundled as `lib/<platform>-tree-sitter[-<grammar>].<ext>`: the tree-sitter core and one
 * library per grammar. They come from the bonede jars, except for the Windows core, which is built from the
 * tree-sitter sources by the workflow `build_tree_sitter_core_windows.yml`. They stay loaded for the lifetime of
 * the process.
 */
internal object NativeLibraries {
    private val libraries = NativeLibraryCache()

    fun coreLibrary(): SymbolLookup = library(Platform.current().coreLibraryName)

    fun library(baseName: String): SymbolLookup = SymbolLookup.libraryLookup(libraries.unpack(baseName), Arena.global())
}
