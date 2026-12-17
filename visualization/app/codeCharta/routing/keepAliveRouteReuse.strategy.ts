import { ActivatedRouteSnapshot, DetachedRouteHandle, RouteReuseStrategy } from "@angular/router"

export class KeepAliveRouteReuseStrategy implements RouteReuseStrategy {
    private readonly detachedHandles = new Map<string, DetachedRouteHandle>()

    /** A route with parameters serves several views, so each of them is kept alive by its own URL. */
    private routeKey(route: ActivatedRouteSnapshot): string | null {
        const path = route.routeConfig?.path
        if (path === undefined) {
            return null
        }
        return path.includes(":") ? route.url.map(segment => segment.path).join("/") : path
    }

    shouldDetach(route: ActivatedRouteSnapshot): boolean {
        return this.routeKey(route) !== null
    }

    store(route: ActivatedRouteSnapshot, handle: DetachedRouteHandle | null): void {
        const key = this.routeKey(route)
        if (key === null) {
            return
        }
        if (handle) {
            this.detachedHandles.set(key, handle)
        } else {
            this.detachedHandles.delete(key)
        }
    }

    shouldAttach(route: ActivatedRouteSnapshot): boolean {
        const key = this.routeKey(route)
        return key !== null && this.detachedHandles.has(key)
    }

    retrieve(route: ActivatedRouteSnapshot): DetachedRouteHandle | null {
        const key = this.routeKey(route)
        return key === null ? null : (this.detachedHandles.get(key) ?? null)
    }

    shouldReuseRoute(future: ActivatedRouteSnapshot, current: ActivatedRouteSnapshot): boolean {
        return future.routeConfig === current.routeConfig && this.routeKey(future) === this.routeKey(current)
    }
}
