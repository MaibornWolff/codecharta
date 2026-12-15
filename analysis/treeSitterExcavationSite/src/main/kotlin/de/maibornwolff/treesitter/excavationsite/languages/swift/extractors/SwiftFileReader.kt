package de.maibornwolff.treesitter.excavationsite.languages.swift.extractors

import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftDeclarationKind
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftFile
import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftImport
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/** Reads the imports, the declarations with their nested types, and the top-level code of a Swift file. */
internal object SwiftFileReader {
    private const val SIMPLE_IDENTIFIER = "simple_identifier"
    private const val TYPE_IDENTIFIER = "type_identifier"
    private const val USER_TYPE = "user_type"
    private const val PATTERN = "pattern"
    private const val IMPORT_DECLARATION = "import_declaration"
    private const val EXPORTED_ATTRIBUTE = "@_exported"
    private const val CLASS_DECLARATION = "class_declaration"
    private const val PROTOCOL_DECLARATION = "protocol_declaration"
    private const val TYPEALIAS_DECLARATION = "typealias_declaration"
    private const val PROPERTY_DECLARATION = "property_declaration"
    private val TYPE_DECLARATIONS = setOf(CLASS_DECLARATION, PROTOCOL_DECLARATION, TYPEALIAS_DECLARATION)
    private val NAMED_FUNCTIONS = setOf("function_declaration", "macro_declaration")
    private val FILE_PRIVATE = setOf("private", "fileprivate")
    private val SCOPED_IMPORT_KINDS = setOf("struct", "class", "enum", "protocol", "typealias", "func", "let", "var")
    private val BODIES = setOf("class_body", "enum_class_body", "protocol_body")
    private val NOT_CODE = setOf(
        "comment",
        "multiline_comment",
        "directive",
        "diagnostic",
        "shebang_line",
        "operator_declaration",
        "precedence_group_declaration"
    )
    private val KIND_OF_KEYWORD = mapOf(
        "class" to SwiftDeclarationKind.CLASS,
        "struct" to SwiftDeclarationKind.STRUCT,
        "actor" to SwiftDeclarationKind.ACTOR,
        "enum" to SwiftDeclarationKind.ENUM,
        "extension" to SwiftDeclarationKind.EXTENSION
    )

    fun read(sourceFile: SyntaxNode): SwiftFile {
        val children = sourceFile.children().toList()
        val code = children.filter { it.type !in NOT_CODE && it.type != IMPORT_DECLARATION && !isDeclaration(it) }
        return SwiftFile(
            imports = children.filter { it.type == IMPORT_DECLARATION }.mapNotNull { importOf(it) },
            declarations = children.filter { isDeclaration(it) }.flatMap { declarationsOf(it) },
            script = code.takeIf { it.isNotEmpty() }?.let { SwiftUses.of(it) }
        )
    }

    private fun isDeclaration(node: SyntaxNode): Boolean =
        node.type in TYPE_DECLARATIONS || node.type in NAMED_FUNCTIONS || node.type == PROPERTY_DECLARATION

    private fun importOf(import: SyntaxNode): SwiftImport? {
        val path = import
            .children()
            .firstOrNull {
                it.type == "identifier"
            }?.children()
            ?.filter { it.type == SIMPLE_IDENTIFIER }
            ?.map { it.text }
            ?.toList()
        val module = path?.firstOrNull() ?: return null
        val isScoped = import.children().any { it.type in SCOPED_IMPORT_KINDS }
        val isExported = import.children().any { modifiers -> modifiers.type == "modifiers" && modifiers.text.contains(EXPORTED_ATTRIBUTE) }
        return SwiftImport(module, path.last().takeIf { isScoped && path.size > 1 }, isExported)
    }

    private fun declarationsOf(node: SyntaxNode): List<SwiftDeclaration> = when (node.type) {
        in TYPE_DECLARATIONS -> listOfNotNull(typeDeclarationOf(node))
        PROPERTY_DECLARATION -> variablesOf(node)
        else -> listOfNotNull(functionOf(node))
    }

    private fun typeDeclarationOf(node: SyntaxNode): SwiftDeclaration? {
        val kind = kindOf(node)
        val extendedType = if (kind == SwiftDeclarationKind.EXTENSION) extendedTypeOf(node) else emptyList()
        val name = extendedType.lastOrNull() ?: node.children().firstOrNull { it.type == TYPE_IDENTIFIER }?.text ?: return null
        val body = node.children().firstOrNull { it.type in BODIES }
        val members = body?.children()?.toList().orEmpty()
        val header = node
            .children()
            .filter { it.type !in BODIES && !(kind == SwiftDeclarationKind.EXTENSION && it.type == USER_TYPE) }
            .toList()
        val typeParameters = SwiftBindings.ownScopeOf(node)
        return SwiftDeclaration(
            name = name,
            kind = kind,
            uses = SwiftUses.of(header + members.filter { it.type !in TYPE_DECLARATIONS }, typeParameters),
            isFilePrivate = isFilePrivate(node),
            extendedType = extendedType,
            members = members.flatMapTo(LinkedHashSet()) { memberNamesOf(it) },
            nestedTypes = members.filter { it.type in TYPE_DECLARATIONS }.mapNotNull { typeDeclarationOf(it) }
        )
    }

    private fun kindOf(node: SyntaxNode): SwiftDeclarationKind = when (node.type) {
        PROTOCOL_DECLARATION -> SwiftDeclarationKind.PROTOCOL
        TYPEALIAS_DECLARATION -> SwiftDeclarationKind.TYPE_ALIAS
        else -> node.children().firstNotNullOfOrNull { KIND_OF_KEYWORD[it.type] } ?: SwiftDeclarationKind.CLASS
    }

    private fun extendedTypeOf(extension: SyntaxNode): List<String> = extension
        .children()
        .firstOrNull { it.type == USER_TYPE }
        ?.children()
        ?.filter { it.type == TYPE_IDENTIFIER }
        ?.map { it.text }
        ?.toList()
        .orEmpty()

    private fun memberNamesOf(member: SyntaxNode): Set<String> = when (member.type) {
        "function_declaration", "protocol_function_declaration" -> setOfNotNull(firstOfType(member, SIMPLE_IDENTIFIER))
        PROPERTY_DECLARATION, "protocol_property_declaration" -> patternNamesOf(member)
        "enum_entry" -> member.children().filter { it.type == SIMPLE_IDENTIFIER }.mapTo(HashSet()) { it.text }
        "associatedtype_declaration" -> setOfNotNull(firstOfType(member, TYPE_IDENTIFIER))
        else -> emptySet()
    }

    // `let sides = 20, other = 3`: one variable per name, each using what the statement writes
    private fun variablesOf(property: SyntaxNode): List<SwiftDeclaration> {
        val uses = SwiftUses.of(listOf(property))
        return patternNamesOf(property).map { SwiftDeclaration(it, SwiftDeclarationKind.VARIABLE, uses, isFilePrivate(property)) }
    }

    private fun functionOf(function: SyntaxNode): SwiftDeclaration? {
        val name = firstOfType(function, SIMPLE_IDENTIFIER) ?: return null
        val kind = if (function.type == "macro_declaration") SwiftDeclarationKind.MACRO else SwiftDeclarationKind.FUNCTION
        return SwiftDeclaration(name, kind, SwiftUses.of(listOf(function)), isFilePrivate(function))
    }

    private fun patternNamesOf(node: SyntaxNode): Set<String> = node
        .children()
        .filter { it.type == PATTERN }
        .flatMap { pattern -> pattern.descendantsOfType(SIMPLE_IDENTIFIER) }
        .toSet()

    private fun SyntaxNode.descendantsOfType(type: String): Sequence<String> =
        children().flatMap { child -> if (child.type == type) sequenceOf(child.text) else child.descendantsOfType(type) }

    private fun isFilePrivate(node: SyntaxNode): Boolean = node
        .children()
        .filter { it.type == "modifiers" }
        .flatMap { it.children() }
        .any { it.type == "visibility_modifier" && it.text in FILE_PRIVATE }

    private fun firstOfType(node: SyntaxNode, type: String): String? = node.children().firstOrNull { it.type == type }?.text
}
