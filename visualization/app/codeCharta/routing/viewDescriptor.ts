import { Signal } from "@angular/core"
import { ViewId } from "./routePaths"

interface ViewJumpTarget {
    label: string
    icon: string
    hoverHint: string
}

export interface ViewDescriptor {
    id: ViewId
    tabLabel: string
    tabTitle: string
    modeGroupLabel: string
    /** Offered in the node context menu when present. */
    jumpTarget?: ViewJumpTarget
    /** A built-in view's availability is answered by the components that know its data. */
    isAvailable?: Signal<boolean>
}

export const BUILT_IN_VIEWS: readonly ViewDescriptor[] = [
    {
        id: "metrics",
        tabLabel: "Metric",
        tabTitle: "Show the 3D metrics map",
        modeGroupLabel: "Metric modes",
        jumpTarget: { label: "Show in Metrics", icon: "fa-solid fa-cubes", hoverHint: "Select this node on the metrics map" }
    },
    {
        id: "domain",
        tabLabel: "Domain",
        tabTitle: "Show the domain-language word cloud",
        modeGroupLabel: "Domain modes",
        jumpTarget: { label: "Show in Domain", icon: "fa-solid fa-cloud", hoverHint: "Show the domain words below this node" }
    },
    {
        id: "dependencies",
        tabLabel: "Dependencies",
        tabTitle: "Show the dependency graph, arranged by level",
        modeGroupLabel: "Dependency modes",
        jumpTarget: {
            label: "Show in Dependencies",
            icon: "fa-solid fa-diagram-project",
            hoverHint: "Show this node in the dependency graph"
        }
    }
]
