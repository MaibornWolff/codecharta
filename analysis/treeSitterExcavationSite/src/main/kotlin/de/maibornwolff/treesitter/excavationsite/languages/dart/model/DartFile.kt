package de.maibornwolff.treesitter.excavationsite.languages.dart.model

import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/** What a Dart file directs and declares, for the name lookup of the dependency parser (`dart.md`). */
data class DartFile(val directives: List<DartDirective>, val declarations: List<DartDeclaration>)

enum class DartDirectiveKind {
    LIBRARY,
    IMPORT,
    EXPORT,
    PART,
    PART_OF
}

/**
 * A directive of a file. [uris] holds the URI it writes, then those of its configurations (`if (dart.library.io)
 * 'io.dart'`); a `library` or `part of` directive that names a library by its dotted name has [libraryName] instead.
 * [shown] is null without a `show` combinator.
 */
data class DartDirective(
    val kind: DartDirectiveKind,
    val uris: List<String> = emptyList(),
    val prefix: String? = null,
    val shown: Set<String>? = null,
    val hidden: Set<String> = emptySet(),
    val libraryName: String? = null
) {
    /** Whether the combinators let [name] through. */
    fun passes(name: String): Boolean = (shown == null || name in shown) && name !in hidden
}

enum class DartDeclarationKind {
    CLASS,
    MIXIN,
    ENUM,
    EXTENSION,
    TYPE_ALIAS,
    FUNCTION,
    VARIABLE
}

/**
 * A top-level declaration with the names its signature and body use, those it binds itself left out, and the
 * [selectedMembers] it writes after a dot. An extension has the [members] it adds; an unnamed one is named after the
 * type it extends, and only its own library sees it.
 */
data class DartDeclaration(
    val name: String,
    val kind: DartDeclarationKind,
    val uses: List<DartUse>,
    val selectedMembers: Set<String> = emptySet(),
    val members: Set<String> = emptySet(),
    val isUnnamed: Boolean = false
) {
    /** Whether only its own library sees it: an unnamed extension, or a name with a leading `_`. */
    val isPrivate: Boolean get() = isUnnamed || name.startsWith(PRIVATE_PREFIX)

    private companion object {
        const val PRIVATE_PREFIX = "_"
    }
}

/**
 * A name a declaration uses, as written: `Creature`, or `model.Creature` with the [qualifier] `model`, which is an
 * import prefix or the declaration whose member it names (`Creature.create`).
 */
data class DartUse(val name: String, val qualifier: String? = null, val usage: TypeUsage = TypeUsage.USAGE)
