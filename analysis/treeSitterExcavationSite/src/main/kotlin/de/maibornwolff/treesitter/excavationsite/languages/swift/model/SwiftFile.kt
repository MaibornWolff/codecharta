package de.maibornwolff.treesitter.excavationsite.languages.swift.model

import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/**
 * What a Swift file imports and declares, for the name lookup of the dependency parser (`swift.md`). [script] holds what
 * the statements outside every declaration use, as in a `main.swift`; null when the file has none.
 */
data class SwiftFile(val imports: List<SwiftImport>, val declarations: List<SwiftDeclaration>, val script: List<SwiftUse>? = null)

/** `import M`, `import struct M.N` with the [declaration] `N`, or `@_exported import M`. */
data class SwiftImport(val module: String, val declaration: String? = null, val isExported: Boolean = false)

enum class SwiftDeclarationKind {
    CLASS,
    STRUCT,
    ACTOR,
    ENUM,
    PROTOCOL,
    TYPE_ALIAS,
    FUNCTION,
    MACRO,
    VARIABLE,
    EXTENSION
}

/**
 * A declaration at the top level of a file or inside a type. An extension has the [extendedType] it names as written
 * and is named after its last segment. [uses] are the names its header and body use, those it binds itself left out,
 * those of its [nestedTypes] too; [members] are the names of its other members.
 */
data class SwiftDeclaration(
    val name: String,
    val kind: SwiftDeclarationKind,
    val uses: List<SwiftUse>,
    val isFilePrivate: Boolean = false,
    val extendedType: List<String> = emptyList(),
    val members: Set<String> = emptySet(),
    val nestedTypes: List<SwiftDeclaration> = emptyList()
)

/**
 * A name as written, `Creature` or the chain `DTO.Creature`, `Cellar.Speed`, `HitPoints.full`: its first segment is
 * looked up, the others are nested types or members. [usage] is inheritance for an entry of an inheritance clause. A
 * member use [isMember] is the one name written after a dot, `title.shouted()` or `.d20`, whose receiver is not looked up,
 * written `self.glow` when the receiver is `self`.
 */
data class SwiftUse(val segments: List<String>, val usage: TypeUsage = TypeUsage.USAGE, val isMember: Boolean = false)
