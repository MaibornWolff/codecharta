package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDeclaration
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDeclarationKind
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartDirective
import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartFile
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode

/**
 * Reads the directives and top-level declarations of a Dart file. The grammar lists the parts of a top-level function
 * or variable side by side, so a declaration is the run of nodes up to its body or its `;`.
 */
internal object DartFileReader {
    private const val IDENTIFIER = "identifier"
    private const val TYPE_IDENTIFIER = "type_identifier"
    private const val ON_KEYWORD = "on"
    private const val UNNAMED_EXTENSION_PREFIX = "extension on "
    private const val EXTENSION_BODY = "extension_body"
    private val ENDS_OF_DECLARATION = setOf("function_body", ";")
    private const val MIXIN_APPLICATION_CLASS = "mixin_application_class"
    private val INTERFACE_MODIFIERS = setOf("abstract", "interface")
    private val VARIABLES = setOf("static_final_declaration", "initialized_identifier", IDENTIFIER)
    private val KIND_OF_TYPE = mapOf(
        "class_definition" to DartDeclarationKind.CLASS,
        "extension_type_declaration" to DartDeclarationKind.EXTENSION_TYPE,
        "mixin_declaration" to DartDeclarationKind.MIXIN,
        "enum_declaration" to DartDeclarationKind.ENUM,
        "extension_declaration" to DartDeclarationKind.EXTENSION,
        "type_alias" to DartDeclarationKind.TYPE_ALIAS
    )

    fun read(program: SyntaxNode): DartFile {
        val directives = mutableListOf<DartDirective>()
        val declarations = mutableListOf<DartDeclaration>()
        val pending = mutableListOf<SyntaxNode>()
        program.children().forEach { child ->
            when (child.type) {
                in DartNodeTypes.COMMENTS -> Unit
                in DartDirectives.TYPES -> directives.addAll(listOfNotNull(DartDirectives.read(child))).also { pending.clear() }
                in KIND_OF_TYPE.keys, in ENDS_OF_DECLARATION ->
                    declarations
                        .addAll(
                            declarationsOf(pending + child)
                        ).also { pending.clear() }
                else -> pending.add(child)
            }
        }
        return DartFile(directives, declarations)
    }

    private fun declarationsOf(nodes: List<SyntaxNode>): List<DartDeclaration> {
        val typeDeclaration = nodes.lastOrNull { it.type in KIND_OF_TYPE }
        if (typeDeclaration != null) return listOfNotNull(typeDeclarationOf(typeDeclaration, nodes))
        val signature = nodes.firstOrNull { it.type in DartNodeTypes.SIGNATURES }
        if (signature != null) return listOfNotNull(functionOf(signature, nodes))
        return variablesOf(nodes)
    }

    private fun typeDeclarationOf(declaration: SyntaxNode, nodes: List<SyntaxNode>): DartDeclaration? {
        val kind = kindOf(declaration)
        if (kind == DartDeclarationKind.EXTENSION) return extensionOf(declaration, nodes)
        val name = if (kind == DartDeclarationKind.TYPE_ALIAS) typeAliasNameOf(declaration)?.text else classNameOf(declaration)
        return name?.let { declarationOf(it, kind, nodes) }
    }

    // Only an `abstract interface class` is a pure interface; an `interface class` can still be built
    private fun kindOf(declaration: SyntaxNode): DartDeclarationKind {
        val modifiers = declaration.children().map { it.type }.toSet()
        return if (modifiers.containsAll(INTERFACE_MODIFIERS)) DartDeclarationKind.INTERFACE else KIND_OF_TYPE.getValue(declaration.type)
    }

    // A mixin application class `class C = Base with Mixin;` holds its name one level down
    private fun classNameOf(declaration: SyntaxNode): String? = (
        declaration.firstIdentifier()
            ?: declaration.children().firstOrNull { it.type == MIXIN_APPLICATION_CLASS }?.firstIdentifier()
    )?.text

    // An unnamed extension is named after the type it extends, as no other declaration can name it
    private fun extensionOf(extension: SyntaxNode, nodes: List<SyntaxNode>): DartDeclaration? {
        val children = extension.children().toList()
        val beforeOn = children.takeWhile { it.type != ON_KEYWORD }
        val name = beforeOn.firstOrNull { it.type == IDENTIFIER }?.text
        val extendedType = children.drop(beforeOn.size + 1).takeWhile { it.type != EXTENSION_BODY }.joinToString("") { it.text }
        if (name == null && extendedType.isEmpty()) return null
        val declaration = declarationOf(name ?: (UNNAMED_EXTENSION_PREFIX + extendedType), DartDeclarationKind.EXTENSION, nodes)
        return declaration.copy(members = membersOf(extension), isUnnamed = name == null)
    }

    private fun membersOf(extension: SyntaxNode): Set<String> = extension
        .children()
        .filter { it.type == EXTENSION_BODY }
        .flatMap { it.children() }
        .flatMap { member -> member.children().filter { it.type in DartNodeTypes.SIGNATURES } }
        .mapNotNull { it.firstIdentifier()?.text }
        .toSet()

    private fun functionOf(signature: SyntaxNode, nodes: List<SyntaxNode>): DartDeclaration? =
        signature.firstIdentifier()?.text?.let { declarationOf(it, DartDeclarationKind.FUNCTION, nodes) }

    private fun declarationOf(name: String, kind: DartDeclarationKind, nodes: List<SyntaxNode>): DartDeclaration {
        val names = DartUses.of(nodes)
        return DartDeclaration(name, kind, names.uses, names.selectedMembers)
    }

    // Each variable of `final a = A(), b = B();` uses the type the statement writes and its own initializer
    private fun variablesOf(nodes: List<SyntaxNode>): List<DartDeclaration> {
        val list = nodes.firstOrNull { it.type in DartNodeTypes.VARIABLE_LISTS } ?: return emptyList()
        val shared = nodes.filter { it.type !in DartNodeTypes.VARIABLE_LISTS }
        return list
            .children()
            .filter { it.type in VARIABLES }
            .mapNotNull { variable ->
                variable.variableName()?.let { declarationOf(it, DartDeclarationKind.VARIABLE, shared + variable) }
            }.toList()
    }
}
