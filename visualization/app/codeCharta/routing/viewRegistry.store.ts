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
}
