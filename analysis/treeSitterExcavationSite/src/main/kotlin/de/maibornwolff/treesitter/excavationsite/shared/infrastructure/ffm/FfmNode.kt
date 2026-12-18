package de.maibornwolff.treesitter.excavationsite.shared.infrastructure.ffm

import de.maibornwolff.treesitter.excavationsite.shared.domain.SyntaxNode
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout.ADDRESS

/**
 * A node of an [FfmSyntaxTree]. It lives until the innermost visit of [FfmSyntaxTree.walk] or read of
 * [FfmSyntaxTree.readReleasingReachedNodes] it was reached in returns; outside both, and the root itself, until the
 * tree is closed. A node kept longer is not detected: its memory is reused, so it reads as another node.
 *
 * @param rememberedParent the parent, where the way the node was reached makes it certain: tree-sitter finds a
 * parent by descending from the root, which costs more with every sibling on the way and adds up for extractors that
 * look at ancestors. Null means the parent has to be asked for, not that there is none
 */
internal class FfmNode(val segment: MemorySegment, private val context: NodeContext, private val rememberedParent: FfmNode? = null) :
    SyntaxNode {
    private val subtreeAddress = segment.get(ADDRESS, TreeSitterApi.NODE_ID_OFFSET).address()
    private var start = UNREAD_POINT
    private var end = UNREAD_POINT

    private var readType: String? = null

    // Read once: metric calculators and extractors ask a node for its type several times
    override val type: String
        get() = readType ?: context.grammar.symbolName(TreeSitterApi.nodeSymbol(segmentUnlessNull())).also { readType = it }
    override val isNull: Boolean get() = subtreeAddress == NULL_ADDRESS
    override val childCount: Int get() = TreeSitterApi.nodeChildCount(segmentUnlessNull())
    override val namedChildCount: Int get() = TreeSitterApi.nodeNamedChildCount(segmentUnlessNull())
    override val startRow: Int get() = PackedPoint.row(startPoint())
    override val startColumn: Int get() = PackedPoint.column(startPoint())
    override val endRow: Int get() = PackedPoint.row(endPoint())
    override val endColumn: Int get() = PackedPoint.column(endPoint())
    override val startByte: Int get() = TreeSitterApi.nodeStartByte(segmentUnlessNull())
    override val endByte: Int get() = TreeSitterApi.nodeEndByte(segmentUnlessNull())
    override val text: String get() = context.sourceText(startByte, endByte)
    override val parent: SyntaxNode
        get() {
            val segment = segmentUnlessNull()
            return rememberedParent ?: FfmNode(TreeSitterApi.nodeParent(context.nodeAllocator, segment), context)
        }

    // A missing token can be the previous sibling of a node and still hang below a deeper node, so the parent of a
    // sibling is not remembered
    override val prevSibling: SyntaxNode get() = FfmNode(TreeSitterApi.nodePrevSibling(context.nodeAllocator, segmentUnlessNull()), context)

    override fun getChild(index: Int): SyntaxNode =
        FfmNode(TreeSitterApi.nodeChild(context.nodeAllocator, segmentUnlessNull(), index), context, this)

    override fun getNamedChild(index: Int): SyntaxNode =
        FfmNode(TreeSitterApi.nodeNamedChild(context.nodeAllocator, segmentUnlessNull(), index), context, this)

    // A field can be inherited from a child that an alias made visible, so its node is not always a direct child
    // and this node is not remembered as its parent
    override fun getChildByFieldName(name: String): SyntaxNode {
        val field = context.fieldName(name)
        val nameLength = (field.byteSize() - 1).toInt()
        return FfmNode(TreeSitterApi.nodeChildByFieldName(context.nodeAllocator, segmentUnlessNull(), field, nameLength), context)
    }

    // tree-sitter finds the child at an index by counting from the first one, which takes quadratic time for all
    // children of a long list; a cursor steps from child to child
    override fun children(): Sequence<SyntaxNode> = Sequence { childrenListed(onlyNamed = false).iterator() }

    override fun namedChildren(): Sequence<SyntaxNode> = Sequence { childrenListed(onlyNamed = true).iterator() }

    // All children are fetched before the first is handed out, so the one cursor of the tree is free again when a
    // caller descends into a child
    private fun childrenListed(onlyNamed: Boolean): List<FfmNode> {
        val cursor = context.childCursorAt(segmentUnlessNull())
        val children = ArrayList<FfmNode>()
        var hasChild = TreeSitterApi.cursorGotoFirstChild(cursor)
        while (hasChild) {
            val markBeforeChild = context.nodeAllocator.mark()
            val child = TreeSitterApi.cursorCurrentNode(context.nodeAllocator, cursor)
            if (onlyNamed && !TreeSitterApi.nodeIsNamed(child)) {
                context.nodeAllocator.release(markBeforeChild)
            } else {
                children.add(FfmNode(child, context, this))
            }
            hasChild = TreeSitterApi.cursorGotoNextSibling(cursor)
        }
        return children
    }

    override fun equals(other: Any?): Boolean = other is FfmNode && other.subtreeAddress == subtreeAddress && other.context === context

    override fun hashCode(): Int = subtreeAddress.hashCode()

    // tree-sitter dereferences a null node, which would crash the JVM instead of throwing
    fun segmentUnlessNull(): MemorySegment {
        check(!isNull) { "The node is a null node" }
        return segment
    }

    private fun startPoint(): Long {
        if (start == UNREAD_POINT) start = PackedPoint.pack(TreeSitterApi.nodeStartPoint(context.pointAllocator, segmentUnlessNull()))
        return start
    }

    private fun endPoint(): Long {
        if (end == UNREAD_POINT) end = PackedPoint.pack(TreeSitterApi.nodeEndPoint(context.pointAllocator, segmentUnlessNull()))
        return end
    }

    companion object {
        private const val UNREAD_POINT = -1L
        private const val NULL_ADDRESS = 0L
    }
}
