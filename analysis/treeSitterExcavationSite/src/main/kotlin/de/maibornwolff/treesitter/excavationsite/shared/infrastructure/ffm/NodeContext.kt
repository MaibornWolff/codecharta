package de.maibornwolff.treesitter.excavationsite.shared.infrastructure.ffm

import java.lang.foreign.MemorySegment
import java.lang.foreign.SegmentAllocator

/** The parsed tree as its nodes see it: where they allocate and what they read from. */
internal interface NodeContext {
    val grammar: FfmGrammar
    val nodeAllocator: BlockAllocator
    val pointAllocator: SegmentAllocator

    fun fieldName(name: String): MemorySegment

    fun sourceText(startByte: Int, endByte: Int): String

    /** The one child cursor of the tree, moved to [parent]; it serves one listing of children at a time. */
    fun childCursorAt(parent: MemorySegment): MemorySegment
}
