package de.maibornwolff.treesitter.excavationsite.languages.javascript.extractors

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import de.maibornwolff.treesitter.excavationsite.shared.domain.UsedType
import de.maibornwolff.treesitter.excavationsite.shared.domain.orNull

/**
 * The member chains read through a name no binding of the module binds: `Intl.Collator.supportedLocalesOf` is one
 * use, which a global namespace of the project may declare a member of or not (decision 16 of
 * `docs/name-resolution/typescript.md`). A JSX tag `<Form.Input />` names the component its first name binds instead.
 */
internal object FreeMemberChains {
    private const val MEMBER_EXPRESSION = "member_expression"
    private const val OBJECT_FIELD = "object"
    private const val QUALIFIER_SEPARATOR = "."

    /** Whether no binding of the module binds [identifier], so that it may name a global. */
    fun isFree(identifier: SyntaxNode, names: ModuleNames): Boolean = !names.binds(identifier.text.trim()) &&
        names.dynamicImports.exportOf(identifier) == null &&
        names.dynamicImports.moduleOf(identifier) == null

    /** The chain [memberExpr] starts on the free name [root], none for a member expression that reads on another one. */
    fun useOf(memberExpr: SyntaxNode, root: SyntaxNode): UsedType? {
        if (!isObjectOf(memberExpr, root) || isJsxTagName(memberExpr)) return null
        val members = NamespaceMembers.memberChainFrom(memberExpr)
        return UsedType(name = (listOf(root.text.trim()) + members).joinToString(QUALIFIER_SEPARATOR))
    }

    /** Whether [identifier] is the first name of a free member chain, which [useOf] reads as a whole. */
    fun startsWith(identifier: SyntaxNode, names: ModuleNames): Boolean {
        val memberExpr = identifier.parent.takeIf { it.type == MEMBER_EXPRESSION } ?: return false
        return isObjectOf(memberExpr, identifier) && !isJsxTagName(memberExpr) && isFree(identifier, names)
    }

    private fun isObjectOf(memberExpr: SyntaxNode, node: SyntaxNode): Boolean {
        val objectNode = memberExpr.getChildByFieldName(OBJECT_FIELD).orNull() ?: return false
        return objectNode.startByte == node.startByte && objectNode.endByte == node.endByte
    }

    private fun isJsxTagName(memberExpr: SyntaxNode): Boolean {
        val outermost = generateSequence(memberExpr) { member -> member.parent.takeIf { it.type == MEMBER_EXPRESSION } }.last()
        return outermost.parent.type in JSX_TAG_ELEMENTS
    }
}
