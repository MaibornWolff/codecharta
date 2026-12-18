/** Which stages of the render pipeline an action makes stale. */
export interface RenderInvalidation {
    /** Re-run the layout and refresh the building mesh. Node heights and footprints come from the
     *  layout, so every transform change needs it. */
    geometry: boolean
    /** Recompute building colours. Cheaper than `geometry`: it walks the nodes the last layout
     *  produced instead of laying them out again. */
    colors: boolean
    labels: boolean
    arrows: boolean
}

export const FULL_INVALIDATION: RenderInvalidation = Object.freeze({
    geometry: true,
    colors: true,
    labels: true,
    arrows: true
})

/**
 * Labels sit on building tops and arrows join building positions, so anything that moves a building
 * makes both stale. Colour labels are picked per colour category, so a recolour makes labels stale
 * too.
 */
export function propagate(invalidation: Partial<RenderInvalidation>): RenderInvalidation {
    const geometry = invalidation.geometry === true
    const colors = geometry || invalidation.colors === true
    return {
        geometry,
        colors,
        labels: colors || invalidation.labels === true,
        arrows: geometry || invalidation.arrows === true
    }
}
