import { Action } from "@ngrx/store"
import {
    invertColorRange,
    invertDeltaColors,
    setAmountOfEdgePreviews,
    setAmountOfTopLabels,
    setColorLabels,
    setColorMetric,
    setColorMode,
    setColorRange,
    setEdgeHeight,
    setEdgeMetric,
    setEnableFloorLabels,
    setGroupLabelCollisions,
    setIsWhiteBackground,
    setLabelMode,
    setLabelSize,
    setLabelsPerMap,
    setMapColors,
    setScaling,
    setShowIncomingEdges,
    setShowMetricLabelNameValue,
    setShowMetricLabelNodeName,
    setShowOutgoingEdges
} from "../../../../stores/mapState/mapState.write.facade"
import { markPackages, setMarkedPackages, unmarkPackage } from "../../../../stores/sharedView/sharedView.write.facade"

import { FULL_INVALIDATION, propagate, RenderInvalidation } from "../../renderInvalidation"

// An action not listed here invalidates everything, so an unmapped action is slow rather than wrong.
const partialInvalidationByActionType = new Map<string, Partial<RenderInvalidation>>([
    [setAmountOfTopLabels.type, { labels: true }],
    [setLabelSize.type, { labels: true }],
    [setLabelMode.type, { labels: true }],
    [setLabelsPerMap.type, { labels: true }],
    [setShowMetricLabelNodeName.type, { labels: true }],
    [setShowMetricLabelNameValue.type, { labels: true }],
    [setEnableFloorLabels.type, { labels: true }],
    [setGroupLabelCollisions.type, { labels: true }],

    [setEdgeMetric.type, { arrows: true }],
    [setEdgeHeight.type, { arrows: true }],
    [setAmountOfEdgePreviews.type, { arrows: true }],
    [setShowIncomingEdges.type, { arrows: true }],
    [setShowOutgoingEdges.type, { arrows: true }],

    [setColorMetric.type, { colors: true }],
    [setColorMode.type, { colors: true }],
    [setColorRange.type, { colors: true }],
    [setMapColors.type, { colors: true }],
    [invertColorRange.type, { colors: true }],
    [invertDeltaColors.type, { colors: true }],
    [setColorLabels.type, { colors: true }],
    [setIsWhiteBackground.type, { colors: true }],
    [setMarkedPackages.type, { colors: true }],
    [markPackages.type, { colors: true }],
    [unmarkPackage.type, { colors: true }],

    // The map is scaled as a whole group, so the buildings' own buffers stay valid.
    [setScaling.type, { labels: true, arrows: true }]
])

export function invalidationForAction(action: Action): RenderInvalidation {
    const partial = partialInvalidationByActionType.get(action.type)
    return partial ? propagate(partial) : { ...FULL_INVALIDATION }
}

export function mergeInvalidations(invalidations: RenderInvalidation[]): RenderInvalidation {
    return propagate({
        geometry: invalidations.some(({ geometry }) => geometry),
        colors: invalidations.some(({ colors }) => colors),
        labels: invalidations.some(({ labels }) => labels),
        arrows: invalidations.some(({ arrows }) => arrows)
    })
}
