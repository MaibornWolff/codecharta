package de.maibornwolff.codecharta.analysers.filters.mergefilter

object MergeResolvers {
    fun recursive(ignoreCase: Boolean = false): MergeResolverStrategy = UnionMergeResolver(ignoreCase)

    fun leaf(addUnmatchedNodes: Boolean, ignoreCase: Boolean = false): MergeResolverStrategy =
        OverlayMergeResolver(addUnmatchedNodes, ignoreCase)
}
