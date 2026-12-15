package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

/** A target `Package.swift` declares: its name, its kind and the `path:` it gives, null for the default folder. */
internal data class SwiftTarget(val name: String, val kind: SwiftTargetKind, val path: String?)

internal enum class SwiftTargetKind(val defaultParents: List<String>) {
    SOURCE(listOf("Sources", "Source", "src", "srcs")),
    TEST(listOf("Tests")),
    PLUGIN(listOf("Plugins"))
}

/**
 * Reads the targets of a `Package.swift` (modules 1 of `swift.md`). Only the arguments written directly in a target's
 * parentheses count, so the `name:` of a `.product(name:package:)` among its dependencies is not taken for its own.
 */
internal object SwiftManifest {
    const val FILE_NAME = "Package.swift"
    private const val VERSIONED_PREFIX = "Package@swift"
    private const val SWIFT_SUFFIX = ".swift"
    private val TARGET_CALL = Regex("""\.(target|executableTarget|testTarget|macro|plugin)\s*\(""")
    private val NAME_ARGUMENT = Regex("""(?:^|[\s,])name\s*:\s*"([^"]*)"""")
    private val PATH_ARGUMENT = Regex("""(?:^|[\s,])path\s*:\s*"([^"]*)"""")
    private val KIND_OF_CALL = mapOf("testTarget" to SwiftTargetKind.TEST, "plugin" to SwiftTargetKind.PLUGIN)
    private val OPENING = setOf('(', '[')
    private val CLOSING = setOf(')', ']')

    /** Whether a file is a manifest, `Package.swift` or a version-specific `Package@swift-5.9.swift`. */
    fun isManifest(fileName: String): Boolean =
        fileName == FILE_NAME || (fileName.startsWith(VERSIONED_PREFIX) && fileName.endsWith(SWIFT_SUFFIX))

    fun targetsOf(manifest: String): List<SwiftTarget> = TARGET_CALL
        .findAll(manifest)
        .mapNotNull { call ->
            val arguments = topLevelArguments(manifest, call.range.last + 1)
            val name = NAME_ARGUMENT.find(arguments)?.groupValues?.get(1) ?: return@mapNotNull null
            val kind = KIND_OF_CALL[call.groupValues[1]] ?: SwiftTargetKind.SOURCE
            SwiftTarget(name, kind, PATH_ARGUMENT.find(arguments)?.groupValues?.get(1))
        }.toList()

    // The text inside the parentheses that open before [start], with every nested call, array and string blanked out
    // except the strings written directly inside
    private fun topLevelArguments(text: String, start: Int): String {
        val arguments = StringBuilder()
        var depth = 0
        var isInString = false
        var index = start
        while (index < text.length && depth >= 0) {
            val character = text[index]
            if (character == '"' && text.getOrNull(index - 1) != '\\') isInString = !isInString
            if (!isInString) depth += nestingChangeOf(character)
            if (depth == 0 && character !in CLOSING) arguments.append(character)
            index++
        }
        return arguments.toString()
    }

    private fun nestingChangeOf(character: Char): Int = when (character) {
        in OPENING -> 1
        in CLOSING -> -1
        else -> 0
    }
}
