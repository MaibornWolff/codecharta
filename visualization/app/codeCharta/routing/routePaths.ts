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

const PLUGIN_ROUTE_PREFIX = "plugin"

export const PLUGIN_VIEW_ROUTE_PATH = `${PLUGIN_ROUTE_PREFIX}/:pluginId/:viewId`

export type BuiltInViewId = keyof typeof routePaths

export type PluginViewId = `${typeof PLUGIN_ROUTE_PREFIX}/${string}/${string}`

export type ViewId = BuiltInViewId | PluginViewId

export const VIEW_IDS = Object.keys(routePaths) as readonly BuiltInViewId[]

const VIEW_ID_FOR_UNRECOGNIZED_URL: ViewId = "metrics"

const PLUGIN_VIEW_LINK = new RegExp(`^/${PLUGIN_ROUTE_PREFIX}/([^/]+)/([^/]+)$`)

export function pluginViewIdOf(pluginId: string, viewId: string): PluginViewId {
    return `${PLUGIN_ROUTE_PREFIX}/${pluginId}/${viewId}`
}

export function isPluginViewId(view: string): view is PluginViewId {
    return PLUGIN_VIEW_LINK.test(absoluteLinkOf(view))
}

export function linkOfView(view: ViewId): string {
    return isPluginViewId(view) ? absoluteLinkOf(view) : routeLinks[view]
}

export function viewIdForLink(url: string): ViewId {
    const linkWithoutQueryString = url.split("?")[0]
    const pluginView = PLUGIN_VIEW_LINK.exec(linkWithoutQueryString)
    if (pluginView) {
        return pluginViewIdOf(pluginView[1], pluginView[2])
    }
    const matchedViewId = VIEW_IDS.find(viewId => routeLinks[viewId] === linkWithoutQueryString)
    return matchedViewId ?? VIEW_ID_FOR_UNRECOGNIZED_URL
}
