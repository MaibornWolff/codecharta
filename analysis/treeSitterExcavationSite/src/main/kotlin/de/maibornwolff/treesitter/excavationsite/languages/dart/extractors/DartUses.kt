package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartUse
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/** The names a declaration uses, and the member names it writes after a dot, which may be members of an extension. */
internal data class DartNames(val uses: List<DartUse>, val selectedMembers: Set<String>)

/**
 * Reads the names a top-level declaration uses. A name bound inside means that binding, so it is no use: a member or a
 * type parameter of a class in all of the class, a parameter in all of its member or function, a local in its block, a
 * loop variable in its loop, a catch or pattern variable in its branch. A member written after a dot is no use either.
 */
internal class DartUses private constructor(private var bound: Set<String>) {
    private val uses = LinkedHashSet<DartUse>()
    private val selectedMembers = LinkedHashSet<String>()

    private fun collectUses(node: SyntaxNode) {
        when (node.type) {
            in NO_USES -> Unit
            in SELECTORS -> node.children().filter { it.type == IDENTIFIER }.forEach { selectedMembers.add(it.text) }
            in QUALIFIED_NAMES -> addQualified(node.children().filter { it.type in NAMES }.toList())
            in BODIES -> DartMembers.of(node).forEach { member -> collectInScope(node, member) }
            in SCOPES -> collectInScope(node, node.children().toList())
            in BRANCHING -> branchesOf(node).forEach { branch -> collectInScope(node, branch) }
            else -> collectSiblings(node, node.children().toList())
        }
    }

    private fun collectInScope(parent: SyntaxNode, children: List<SyntaxNode>) {
        val boundAround = bound
        bound = boundAround + children.flatMap { boundInScope(it) }
        collectSiblings(parent, children)
        bound = boundAround
    }

    private fun addUse(use: DartUse) {
        if ((use.qualifier ?: use.name) !in bound) uses.add(use)
    }

    private fun collectSiblings(parent: SyntaxNode?, children: List<SyntaxNode>) {
        val declared = parent?.let { DartBindings.namesBoundBy(it) }.orEmpty().map { it.startByte }.toSet()
        var index = 0
        while (index < children.size) {
            val child = children[index]
            index += when {
                child.type !in NAMES -> 1.also {
                    shorthandFieldOf(parent, children, index)?.let { selectedMembers.add(it) }
                    collectUses(child)
                }
                child.startByte in declared || parent?.type in LABEL_HOLDERS -> 1
                isMemberAfterDot(children, index) || isFieldName(parent, children, index) -> 1.also { selectedMembers.add(child.text) }
                else -> addName(children, index, usageOfDirectChild(parent, children, index))
            }
        }
    }

    // A name and how many children it takes: `p . Item` is one qualified name, `p` before a `.member` selector too
    private fun addName(children: List<SyntaxNode>, index: Int, usage: TypeUsage): Int {
        val name = children[index]
        val qualified = children.getOrNull(index + 2)
        if (children.getOrNull(index + 1)?.type == DOT && qualified != null && qualified.type in NAMES) {
            addUse(DartUse(qualified.text, name.text, usage))
            selectedMembers.add(qualified.text)
            return QUALIFIED_NAME_LENGTH
        }
        val member = memberSelectedOn(children.getOrNull(index + 1))
        addUse(if (member == null) DartUse(name.text, usage = usage) else DartUse(member, name.text, usage))
        return 1
    }

    private fun memberSelectedOn(next: SyntaxNode?): String? {
        if (next?.type != SELECTOR) return null
        val selector = next.namedChildren().firstOrNull()?.takeIf { it.type in MEMBER_SELECTORS } ?: return null
        return selector.children().firstOrNull { it.type == IDENTIFIER }?.text
    }

    private fun addQualified(names: List<SyntaxNode>) {
        names.drop(1).forEach { selectedMembers.add(it.text) }
        when (names.size) {
            0 -> Unit
            1 -> addUse(DartUse(names[0].text))
            else -> addUse(DartUse(names[1].text, names[0].text))
        }
    }

    private fun isMemberAfterDot(children: List<SyntaxNode>, index: Int): Boolean = children.getOrNull(index - 1)?.type == DOT

    // `Point(:x)` matches the getter `x` and names its variable after it
    private fun shorthandFieldOf(parent: SyntaxNode?, children: List<SyntaxNode>, index: Int): String? {
        val isShorthand = parent?.type in PATTERNS_WITH_FIELDS &&
            children.getOrNull(index - 1)?.type == COLON &&
            children.getOrNull(index - 2)?.type !in NAMES
        return if (isShorthand) children[index].firstIdentifier()?.text else null
    }

    // `Rect(width: final w)` matches the getter `width` of the value
    private fun isFieldName(parent: SyntaxNode?, children: List<SyntaxNode>, index: Int): Boolean =
        parent?.type in PATTERNS_WITH_FIELDS && children.getOrNull(index + 1)?.type == COLON

    private fun usageOfDirectChild(parent: SyntaxNode?, children: List<SyntaxNode>, index: Int): TypeUsage {
        if (parent == null || children[index].type != TYPE_IDENTIFIER) return TypeUsage.USAGE
        if (parent.type == MIXIN_DECLARATION && children.take(index).any { it.type == ON_KEYWORD }) return TypeUsage.INHERITANCE
        return USAGE_OF_DIRECT_TYPES[parent.type] ?: TypeUsage.USAGE
    }

    companion object {
        private const val IDENTIFIER = "identifier"
        private const val TYPE_IDENTIFIER = "type_identifier"
        private const val ESCAPED_IDENTIFIER = "identifier_dollar_escaped"
        private const val DOT = "."
        private const val SELECTOR = "selector"
        private const val ON_KEYWORD = "on"
        private const val MIXIN_DECLARATION = "mixin_declaration"
        private const val QUALIFIED_NAME_LENGTH = 3
        private val NAMES = setOf(IDENTIFIER, TYPE_IDENTIFIER, ESCAPED_IDENTIFIER)
        private const val COLON = ":"
        private val LABEL_HOLDERS = setOf("labeled_statement", "break_statement", "continue_statement")
        private val PATTERNS_WITH_FIELDS = setOf("object_pattern", "record_pattern")
        private val QUALIFIED_NAMES = setOf("scoped_identifier", "qualified")
        private val BODIES = DartMembers.BODIES
        private const val BLOCK = "block"
        private const val ELSE_KEYWORD = "else"
        private const val LOCAL_FUNCTION = "lambda_expression"
        private val SCOPES = setOf(
            BLOCK,
            LOCAL_FUNCTION,
            "function_expression",
            "for_statement",
            "for_element",
            "switch_statement_case",
            "switch_statement_default",
            "switch_expression_case"
        )
        private val BRANCHING = setOf("try_statement", "if_statement", "if_element")
        private val MEMBER_SELECTORS = setOf("unconditional_assignable_selector", "conditional_assignable_selector")
        private val SELECTORS = MEMBER_SELECTORS + "cascade_selector"
        private val NO_USES = setOf(
            "comment",
            "documentation_comment",
            "label",
            "dotted_identifier_list",
            "constructor_param",
            "super_formal_parameter"
        )
        private val USAGE_OF_DIRECT_TYPES = mapOf(
            "superclass" to TypeUsage.INHERITANCE,
            "mixins" to TypeUsage.INHERITANCE,
            "mixin_application" to TypeUsage.INHERITANCE,
            "interfaces" to TypeUsage.IMPLEMENTATION
        )

        fun of(nodes: List<SyntaxNode>): DartNames {
            val reader = DartUses(nodes.flatMapTo(HashSet()) { boundInScope(it) })
            reader.collectSiblings(null, nodes)
            return DartNames(reader.uses.toList(), reader.selectedMembers)
        }

        // The names a node binds in the scope it stands in: of a class body its members, of a nested scope nothing but
        // the name of a local function
        private fun boundInScope(node: SyntaxNode): Set<String> = when (node.type) {
            in BODIES -> DartMembers.namesOf(node)
            LOCAL_FUNCTION -> setOfNotNull(node.children().firstNotNullOfOrNull { it.firstIdentifier() }?.text)
            in SCOPES, in BRANCHING -> emptySet()
            else -> DartBindings.namesBoundBy(node).mapTo(HashSet()) { it.text } + node.children().flatMap { boundInScope(it) }
        }

        // A catch or pattern variable binds up to the end of its branch: the block after it, or the `else`
        private fun branchesOf(node: SyntaxNode): List<List<SyntaxNode>> {
            val branches = mutableListOf(mutableListOf<SyntaxNode>())
            node.children().forEach { child ->
                if (child.type == ELSE_KEYWORD) branches.add(mutableListOf())
                branches.last().add(child)
                if (child.type == BLOCK) branches.add(mutableListOf())
            }
            return branches.filter { it.isNotEmpty() }
        }
    }
}
