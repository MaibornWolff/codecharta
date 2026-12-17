import { ChangeDetectionStrategy, Component, computed, DestroyRef, ElementRef, inject, Signal, signal } from "@angular/core"
import { toSignal } from "@angular/core/rxjs-interop"
import { RouterLink, RouterLinkActive } from "@angular/router"
import { ActiveViewStore } from "../../../../routing/activeView.store"
import { BuiltInViewId, linkOfView, ViewId } from "../../../../routing/routePaths"
import { ViewDescriptor } from "../../../../routing/viewDescriptor"
import { ViewRegistryStore } from "../../../../routing/viewRegistry.store"
import { ViewSwitcherReadStore } from "../../stores/viewSwitcher.read.store"
import { ViewModeBarComponent } from "../viewModeBar/viewModeBar.component"

/** The mode bar floats below the nav bar, so the pointer crosses a seam on its way down into it.
 * Closing on a short delay instead of straight on mouseleave keeps it reachable. */
const CLOSE_MODE_BAR_DELAY_MS = 200

const DEFAULT_VIEW_LINK = "/"

interface ViewTab {
    view: ViewId
    label: string
    title: string
    link: string
    /** The default view's link is a prefix of every other view's link. */
    matchesExactly: boolean
}

@Component({
    selector: "cc-view-switcher",
    templateUrl: "./viewSwitcher.component.html",
    imports: [RouterLink, RouterLinkActive, ViewModeBarComponent],
    changeDetection: ChangeDetectionStrategy.OnPush,
    standalone: true,
    host: { class: "contents" }
})
export class ViewSwitcherComponent {
    private readonly readStore = inject(ViewSwitcherReadStore)
    private readonly viewRegistryStore = inject(ViewRegistryStore)
    private readonly hostElement = inject<ElementRef<HTMLElement>>(ElementRef)

    private readonly isBuiltInViewAvailable: Record<BuiltInViewId, Signal<boolean>> = {
        metrics: signal(true),
        domain: this.readStore.isDomainViewAvailable,
        dependencies: this.readStore.isDependencyViewAvailable
    }
    readonly availableTabs = computed<ViewTab[]>(() =>
        this.viewRegistryStore
            .views()
            .filter(view => this.isAvailable(view))
            .map(view => {
                const link = linkOfView(view.id)
                return { view: view.id, label: view.tabLabel, title: view.tabTitle, link, matchesExactly: link === DEFAULT_VIEW_LINK }
            })
    )
    readonly activeView = toSignal(inject(ActiveViewStore).activeView$, { requireSync: true })

    readonly previewedView = signal<ViewId | null>(null)

    private pendingClose: ReturnType<typeof setTimeout> | null = null

    constructor() {
        inject(DestroyRef).onDestroy(() => this.cancelPendingClose())
    }

    private isAvailable(view: ViewDescriptor): boolean {
        const isAvailable = view.isAvailable ?? this.isBuiltInViewAvailable[view.id as BuiltInViewId]
        return isAvailable()
    }

    openModeBar(view: ViewId) {
        this.cancelPendingClose()
        this.previewedView.set(view)
    }

    cancelPendingClose() {
        if (this.pendingClose !== null) {
            clearTimeout(this.pendingClose)
            this.pendingClose = null
        }
    }

    scheduleClosingModeBar() {
        this.cancelPendingClose()
        this.pendingClose = setTimeout(() => this.closeModeBar(), CLOSE_MODE_BAR_DELAY_MS)
    }

    closeModeBarWhenFocusLeaves(event: FocusEvent) {
        const nextFocused = event.relatedTarget
        if (!(nextFocused instanceof Node) || !this.hostElement.nativeElement.contains(nextFocused)) {
            this.closeModeBar()
        }
    }

    /** A pick is made, so the bar has served its purpose — and left open under a resting pointer it
     * would keep covering whatever sits below the nav bar. */
    closeModeBar() {
        this.cancelPendingClose()
        this.previewedView.set(null)
    }
}
