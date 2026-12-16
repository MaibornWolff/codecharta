package de.maibornwolff.treesitter.excavationsite.languages.swift.extractors

import de.maibornwolff.treesitter.excavationsite.languages.swift.model.SwiftUse
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/**
 * Reads the names a declaration uses, each as the chain it is written as (`DTO.Creature`, `HitPoints.full`). A name
 * bound inside means that binding, so it is no use: a generic parameter, a parameter, a local of its block, a variable
 * of an `if let` up to its `else`, of a loop, a case or a catch in its branch. A name after a dot, also one written
 * without its type (`.flying`), is a member use of its own besides the chain it ends.
 */
internal class SwiftUses private constructor(private var bound: Set<String>) {
    private val uses = LinkedHashSet<SwiftUse>()

    private fun collect(node: SyntaxNode) {
        when (node.type) {
            in NO_USES -> Unit
            USER_TYPE -> addType(node, TypeUsage.USAGE)
            INHERITANCE_SPECIFIER -> node.children().forEach {
                if (it.type ==
                    USER_TYPE
                ) {
                    addType(it, TypeUsage.INHERITANCE)
                } else {
                    collect(it)
                }
            }
            NAVIGATION_EXPRESSION -> collectNavigation(node)
            KEY_PATH_EXPRESSION -> addChain(listOfNotNull(node.children().firstOrNull { it.type == TYPE_IDENTIFIER }?.text))
            PREFIX_EXPRESSION -> if (node.children().firstOrNull()?.type == DOT) addImplicitMember(node) else collectChildren(node)
            MACRO_INVOCATION -> collectChildren(node)
            in PATTERNS -> node.children().forEach { if (it.type != SIMPLE_IDENTIFIER) collect(it) }
            in SCOPES -> collectInScope(node, SwiftBindings.ownScopeOf(node), node.children().toList())
            in CONDITIONALS -> collectConditional(node)
            else -> collectChildren(node)
        }
    }

    private fun collectChildren(node: SyntaxNode) = collectSiblings(node, node.children().toList())

    private fun collectInScope(parent: SyntaxNode, names: Set<String>, children: List<SyntaxNode>) {
        val boundAround = bound
        bound = boundAround + names
        collectSiblings(parent, children)
        bound = boundAround
    }

    // An `if let` binds up to its `else`; the `else` branch sees the names around the statement
    private fun collectConditional(node: SyntaxNode) {
        val children = node.children().toList()
        val elseAt = children.indexOfFirst { it.type == ELSE_KEYWORD }.takeIf { it >= 0 } ?: children.size
        collectInScope(node, SwiftBindings.ownScopeOf(node), children.take(elseAt))
        collectSiblings(node, children.drop(elseAt))
    }

    private fun collectSiblings(parent: SyntaxNode, children: List<SyntaxNode>) {
        children.forEachIndexed { index, child ->
            if (child.type != SIMPLE_IDENTIFIER) {
                collect(child)
            } else if (isUse(parent, children, index)) {
                addChain(listOf(child.text))
            }
        }
    }

    private fun isUse(parent: SyntaxNode, children: List<SyntaxNode>, index: Int): Boolean {
        val before = children.getOrNull(index - 1)?.type
        val after = children.getOrNull(index + 1)?.type
        return before != DOT && before != VALUE_BINDING_PATTERN && !(parent.type in LABELLED && after == COLON)
    }

    private fun collectNavigation(node: SyntaxNode) {
        val chain = chainOf(node)
        if (chain != null) {
            chain.drop(1).forEach { addMember(listOf(it)) }
            addChain(chain)
        } else {
            val receiver = node.children().firstOrNull()
            suffixNameOf(node)?.let { addMember(if (receiver?.type == SELF_EXPRESSION) listOf(SELF, it) else listOf(it)) }
            receiver?.let { collect(it) }
        }
    }

    private fun addImplicitMember(prefix: SyntaxNode) {
        prefix.children().firstOrNull { it.type == SIMPLE_IDENTIFIER }?.let { addMember(listOf(it.text)) }
    }

    private fun addMember(segments: List<String>) {
        uses.add(SwiftUse(segments, isMember = true))
    }

    private fun addType(userType: SyntaxNode, usage: TypeUsage) {
        val segments = userType.children().filter { it.type == TYPE_IDENTIFIER }.map { it.text }.toList()
        if (segments.isNotEmpty() && segments.first() !in bound) uses.add(SwiftUse(segments, usage))
        userType.children().filter { it.type != TYPE_IDENTIFIER }.forEach { collect(it) }
    }

    private fun addChain(chain: List<String>) {
        val head = chain.firstOrNull() ?: return
        if (head !in bound && head !in SELF_NAMES) uses.add(SwiftUse(chain))
    }

    companion object {
        private const val SIMPLE_IDENTIFIER = "simple_identifier"
        private const val TYPE_IDENTIFIER = "type_identifier"
        private const val USER_TYPE = "user_type"
        private const val INHERITANCE_SPECIFIER = "inheritance_specifier"
        private const val NAVIGATION_EXPRESSION = "navigation_expression"
        private const val NAVIGATION_SUFFIX = "navigation_suffix"
        private const val KEY_PATH_EXPRESSION = "key_path_expression"
        private const val PREFIX_EXPRESSION = "prefix_expression"
        private const val MACRO_INVOCATION = "macro_invocation"
        private const val VALUE_BINDING_PATTERN = "value_binding_pattern"
        private const val ELSE_KEYWORD = "else"
        private const val DOT = "."
        private const val COLON = ":"
        private const val SELF = "self"
        private const val SELF_EXPRESSION = "self_expression"
        private val SELF_NAMES = setOf(SELF, "Self", "super", "_")
        private val NO_USES = setOf(
            "comment",
            "multiline_comment",
            "directive",
            "diagnostic",
            "navigation_suffix",
            "value_argument_label",
            "value_binding_pattern",
            "identifier",
            SELF_EXPRESSION,
            "super_expression",
            "external_macro_definition",
            "import_declaration"
        )
        private val PATTERNS = setOf("pattern", "enum_entry", "parameter", "lambda_parameter", "capture_list_item")
        private val LABELLED = setOf("attribute", "tuple_expression", "tuple_type_item")
        private val SCOPES = SwiftBindings.SCOPES
        private val CONDITIONALS = setOf("if_statement", "while_statement")

        /** The uses of [nodes], read with the names [bound] around them bound. */
        fun of(nodes: List<SyntaxNode>, bound: Set<String> = emptySet()): List<SwiftUse> {
            val reader = SwiftUses(bound)
            nodes.forEach { reader.collect(it) }
            return reader.uses.toList()
        }

        // `Cellar.Speed`, `\Creature.hitPoints`: the names of a chain that starts with a name; null for `make().speed`
        private fun chainOf(node: SyntaxNode): List<String>? = when (node.type) {
            SIMPLE_IDENTIFIER -> listOf(node.text)
            KEY_PATH_EXPRESSION -> node.children().firstOrNull { it.type == TYPE_IDENTIFIER }?.let { listOf(it.text) }
            NAVIGATION_EXPRESSION -> {
                val suffix = suffixNameOf(node)
                val target = node.children().firstOrNull()
                if (suffix == null || target == null) null else chainOf(target)?.plus(suffix)
            }
            else -> null
        }

        private fun suffixNameOf(navigation: SyntaxNode): String? = navigation
            .children()
            .firstOrNull { it.type == NAVIGATION_SUFFIX }
            ?.children()
            ?.lastOrNull { it.type == SIMPLE_IDENTIFIER }
            ?.text
    }
}
