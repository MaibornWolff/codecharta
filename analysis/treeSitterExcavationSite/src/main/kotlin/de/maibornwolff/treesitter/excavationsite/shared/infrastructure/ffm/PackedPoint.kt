package de.maibornwolff.treesitter.excavationsite.shared.infrastructure.ffm

import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout.JAVA_INT

/** A `TSPoint` packed into one long, so a node caches a position without holding on to the reused point buffer. */
internal object PackedPoint {
    private const val UNSIGNED_INT_MASK = 0xFFFFFFFFL

    fun pack(point: MemorySegment): Long {
        val row = point.get(JAVA_INT, TreeSitterApi.POINT_ROW_OFFSET).toLong()
        val column = point.get(JAVA_INT, TreeSitterApi.POINT_COLUMN_OFFSET).toLong()
        return (row shl Int.SIZE_BITS) or (column and UNSIGNED_INT_MASK)
    }

    fun row(packedPoint: Long): Int = (packedPoint ushr Int.SIZE_BITS).toInt()

    fun column(packedPoint: Long): Int = packedPoint.toInt()
}
