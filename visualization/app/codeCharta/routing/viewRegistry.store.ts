import { computed, Injectable, Signal, signal } from "@angular/core"
import { ViewId } from "./routePaths"
import { BUILT_IN_VIEWS, ViewDescriptor } from "./viewDescriptor"

/** Every view the app can show, in tab order. */
@Injectable({ providedIn: "root" })
export class ViewRegistryStore {
    private readonly registeredViews = signal<readonly ViewDescriptor[]>(BUILT_IN_VIEWS)

    readonly views: Signal<readonly ViewDescriptor[]> = this.registeredViews.asReadonly()

    private readonly viewsById = computed(() => new Map(this.registeredViews().map(view => [view.id, view])))

    descriptorOf(view: ViewId): ViewDescriptor | undefined {
        return this.viewsById().get(view)
    }

    /** Adds the views after the registered ones, replacing those with the same id in place. */
    register(views: readonly ViewDescriptor[]): void {
        const added = new Map(views.map(view => [view.id, view]))
        const kept = this.registeredViews().map(view => added.get(view.id) ?? view)
        const keptIds = new Set(kept.map(view => view.id))
        this.registeredViews.set([...kept, ...views.filter(view => !keptIds.has(view.id))])
    }

    unregister(viewIds: readonly ViewId[]): void {
        const removed = new Set(viewIds)
        this.registeredViews.set(this.registeredViews().filter(view => !removed.has(view.id)))
    }
}
