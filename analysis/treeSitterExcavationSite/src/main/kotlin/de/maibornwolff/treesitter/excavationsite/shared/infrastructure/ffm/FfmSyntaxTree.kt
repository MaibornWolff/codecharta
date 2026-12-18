package de.maibornwolff.treesitter.excavationsite.shared.infrastructure.ffm

import de.maibornwolff.treesitter.excavationsite.shared.domain.GrammarUnavailableException
import java.lang.foreign.Arena
import java.lang.foreign.MemorySegment
import java.lang.foreign.SegmentAllocator
import java.lang.foreign.ValueLayout.JAVA_BYTE

/**
 * A parsed file and the source it was parsed from. The source and all nodes live in one confined arena that [close]
 * frees together with the tree, so a tree and its nodes must stay on the thread that parsed them and must not be
 * used after [close].
 */
internal class FfmSyntaxTree private constructor(
    private val arena: Arena,
    private val tree: MemorySegment,
    private val source: MemorySegment,
    override val grammar: FfmGrammar
) : NodeContext,
    AutoCloseable {
    override val nodeAllocator = BlockAllocator(arena)
    private val pointBuffer = arena.allocate(TreeSitterApi.POINT)
    override val pointAllocator = SegmentAllocator { _, _ -> pointBuffer }
    private val fieldNames = HashMap<String, MemorySegment>()
    private var childCursor: MemorySegment? = null

    val rootNode = FfmNode(TreeSitterApi.treeRootNode(nodeAllocator, tree), this)

    override fun fieldName(name: String): MemorySegment = fieldNames.getOrPut(name) { arena.allocateFrom(name) }

    override fun sourceText(startByte: Int, endByte: Int): String {
        val bytes = source.asSlice(startByte.toLong(), (endByte - startByte).toLong()).toArray(JAVA_BYTE)
        return String(bytes, Charsets.UTF_8)
    }

    /**
     * Pre-order and iterative, so deeply nested code cannot overflow the stack. A visited
     * node and every node reached from it are valid only during that visit. Only the ancestors of the visited node
     * are kept, as its remembered parents, so the memory of a walk grows with the depth of the tree and not with its
     * size.
     */
    fun walk(visitor: (node: FfmNode, nodeType: String) -> Unit) {
        val cursor = TreeSitterApi.cursorNew(arena, rootNode.segment)
        val openAncestors = ArrayList<OpenAncestor>()
        try {
            var hasNode = true
            while (hasNode) {
                val markBeforeNode = nodeAllocator.mark()
                val node = FfmNode(TreeSitterApi.cursorCurrentNode(nodeAllocator, cursor), this, openAncestors.lastOrNull()?.node)
                releasingReachedNodes { visitor(node, node.type) }
                if (TreeSitterApi.cursorGotoFirstChild(cursor)) {
                    openAncestors.add(OpenAncestor(node, markBeforeNode))
                } else {
                    nodeAllocator.release(markBeforeNode)
                    hasNode = gotoNextSiblingClosingFinishedAncestors(cursor, openAncestors)
                }
            }
        } finally {
            TreeSitterApi.cursorDelete(cursor)
        }
    }

    private fun gotoNextSiblingClosingFinishedAncestors(cursor: MemorySegment, openAncestors: ArrayList<OpenAncestor>): Boolean {
        while (!TreeSitterApi.cursorGotoNextSibling(cursor)) {
            if (!TreeSitterApi.cursorGotoParent(cursor)) return false
            nodeAllocator.release(openAncestors.removeLast().markBeforeNode)
        }
        return true
    }

    private class OpenAncestor(val node: FfmNode, val markBeforeNode: Long)

    /**
     * For extraction that traverses on its own instead of being visited by [walk]. What [read] returns must not hold
     * a node.
     */
    fun <T> readReleasingReachedNodes(read: (root: FfmNode) -> T): T = releasingReachedNodes { read(rootNode) }

    private inline fun <T> releasingReachedNodes(reach: () -> T): T {
        val markBeforeReaching = nodeAllocator.mark()
        try {
            return reach()
        } finally {
            nodeAllocator.release(markBeforeReaching)
        }
    }

    override fun childCursorAt(parent: MemorySegment): MemorySegment {
        val existingCursor = childCursor
        if (existingCursor == null) return TreeSitterApi.cursorNew(arena, parent).also { childCursor = it }
        TreeSitterApi.cursorReset(existingCursor, parent)
        return existingCursor
    }

    internal var isShared = false
    var isLeased = false
        private set
    private var markWhenLeased = 0L

    // A shared tree is closed by its sharing scope; closing it here only gives it back
    override fun close() {
        if (isShared) {
            nodeAllocator.release(markWhenLeased)
            isLeased = false
            return
        }
        closeTree()
    }

    fun lease() {
        isLeased = true
        markWhenLeased = nodeAllocator.mark()
    }

    fun closeTree() {
        if (!arena.scope().isAlive) return
        childCursor?.let { TreeSitterApi.cursorDelete(it) }
        arena.close()
        TreeSitterApi.treeDelete(tree)
    }

    companion object {
        /** Set while the parses of this thread are shared, see [SharedParses]. */
        val lenderOfThread = ThreadLocal<TreeLender<FfmSyntaxTree>>()

        fun parse(content: String, grammar: FfmGrammar): FfmSyntaxTree {
            val lender = lenderOfThread.get() ?: return parseOwnTree(content, grammar)
            return lender.lend(content, grammar) { parseOwnTree(content, grammar) }
        }

        private fun parseOwnTree(content: String, grammar: FfmGrammar): FfmSyntaxTree {
            val arena = Arena.ofConfined()
            try {
                val nullTerminatedSource = arena.allocateFrom(content)
                return FfmSyntaxTree(arena, parse(nullTerminatedSource, grammar), nullTerminatedSource, grammar)
            } catch (failure: Throwable) {
                arena.close()
                throw failure
            }
        }

        private fun parse(nullTerminatedSource: MemorySegment, grammar: FfmGrammar): MemorySegment {
            val parser = TreeSitterApi.parserNew()
            try {
                if (!TreeSitterApi.parserSetLanguage(parser, grammar.language)) {
                    throw GrammarUnavailableException("The grammar is incompatible with the tree-sitter core library")
                }
                val sourceLength = (nullTerminatedSource.byteSize() - 1).toInt()
                val tree = TreeSitterApi.parserParseString(parser, nullTerminatedSource, sourceLength)
                check(tree != MemorySegment.NULL) { "tree-sitter could not parse the source" }
                return tree
            } finally {
                TreeSitterApi.parserDelete(parser)
            }
        }
    }
}
