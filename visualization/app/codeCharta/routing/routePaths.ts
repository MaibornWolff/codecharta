export const routePaths = {
    metrics: "",
    domain: "domain",
    dependencies: "dependencies"
} as const

const absoluteLinkOf = (routePath: string) => `/${routePath}`

export const routeLinks = {
    metrics: absoluteLinkOf(routePaths.metrics),
    domain: absoluteLinkOf(routePaths.domain),
    dependencies: absoluteLinkOf(routePaths.dependencies)
} as const

export type ViewId = keyof typeof routePaths

export function linkOfView(view: ViewId): string {
    return routeLinks[view]
}

export const VIEW_IDS = Object.keys(routePaths) as readonly ViewId[]

const VIEW_ID_FOR_UNRECOGNIZED_URL: ViewId = "metrics"

export function viewIdForRoutePath(routePath: string): ViewId {
    return viewIdForLink(absoluteLinkOf(routePath))
}

export function viewIdForLink(url: string): ViewId {
    const linkWithoutQueryString = url.split("?")[0]
    const matchedViewId = VIEW_IDS.find(viewId => routeLinks[viewId] === linkWithoutQueryString)
    return matchedViewId ?? VIEW_ID_FOR_UNRECOGNIZED_URL
}
