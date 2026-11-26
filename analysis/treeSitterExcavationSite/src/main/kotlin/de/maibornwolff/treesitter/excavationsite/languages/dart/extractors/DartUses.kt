package de.maibornwolff.treesitter.excavationsite.languages.dart.extractors

import de.maibornwolff.treesitter.excavationsite.languages.dart.model.DartUse
import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.TypeUsage

/** The names a declaration uses, and the member names it writes after a dot, which may be members of an extension. */
internal data class DartNames(val uses: List<DartUse>, val selectedMembers: Set<String>)

/**
 * Reads the names a top-level declaration uses. A name it binds anywhere inside, a parameter, a local, a member or a
 * type parameter, means that binding in all of it, so it is no use; a member written after a dot is none either.
 */
internal class DartUses private constructor() {
    private val uses = LinkedHashSet<DartUse>()
    private val selectedMembers = LinkedHashSet<String>()

    private fun collectUses(node: SyntaxNode) {
        when (node.type) {
            in NO_USES -> Unit
            in SELECTORS -> node.children().filter { it.type == IDENTIFIER }.forEach { selectedMembers.add(it.text) }
            in QUALIFIED_NAMES -> addQualified(node.children().filter { it.type in NAMES }.toList())
            else -> collectSiblings(node, node.children().toList())
        }
    }

    private fun collectSiblings(parent: SyntaxNode?, children: List<SyntaxNode>) {
        val declared = parent?.let { DartBindings.namesBoundBy(it) }.orEmpty().map { it.startByte }.toSet()
        var index = 0
        while (index < children.size) {
            val child = children[index]
            index += when {
                child.type !in NAMES -> 1.also { collectUses(child) }
                child.startByte in declared -> 1
                isMemberAfterDot(children, index) -> 1.also { selectedMembers.add(child.text) }
                else -> addName(children, index, usageOfDirectChild(parent, children, index))
            }
        }
    }

    // A name and how many children it takes: `p . Item` is one qualified name, `p` before a `.member` selector too
    private fun addName(children: List<SyntaxNode>, index: Int, usage: TypeUsage): Int {
        val name = children[index]
        val qualified = children.getOrNull(index + 2)
        if (children.getOrNull(index + 1)?.type == DOT && qualified != null && qualified.type in NAMES) {
            uses.add(DartUse(qualified.text, name.text, usage))
            selectedMembers.add(qualified.text)
            return QUALIFIED_NAME_LENGTH
        }
        val member = memberSelectedOn(children.getOrNull(index + 1))
        uses.add(if (member == null) DartUse(name.text, usage = usage) else DartUse(member, name.text, usage))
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
            1 -> uses.add(DartUse(names[0].text))
            else -> uses.add(DartUse(names[1].text, names[0].text))
        }
    }

    private fun isMemberAfterDot(children: List<SyntaxNode>, index: Int): Boolean = children.getOrNull(index - 1)?.type == DOT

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
        private val QUALIFIED_NAMES = setOf("scoped_identifier", "qualified")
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
            "interfaces" to TypeUsage.IMPLEMENTATION
        )

        fun of(nodes: List<SyntaxNode>): DartNames {
            val bound = HashSet<String>()
            nodes.forEach { collectBound(it, bound) }
            val reader = DartUses()
            reader.collectSiblings(null, nodes)
            return DartNames(reader.uses.filterNot { (it.qualifier ?: it.name) in bound }, reader.selectedMembers)
        }

        private fun collectBound(node: SyntaxNode, bound: MutableSet<String>) {
            DartBindings.namesBoundBy(node).forEach { bound.add(it.text) }
            node.children().forEach { collectBound(it, bound) }
        }
    }
}
