import { ChangeDetectionStrategy, Component, computed, ElementRef, effect, inject, signal, untracked, viewChild } from "@angular/core"
import { ActivatedRoute } from "@angular/router"
import { pluginViewIdOf } from "../../../../routing/routePaths"
import { showHandedOverNodeOnArrival } from "../../../../routing/showHandedOverNodeOnArrival"
import { PluginRegistryStore } from "../../stores/pluginRegistry.store"
import { PluginRuntimeStore, RunningView } from "../../stores/pluginRuntime.store"
import { PluginViewSession, PluginViewSessionStore } from "../../stores/pluginViewSession.store"

@Component({
    selector: "cc-plugin-view-host",
    templateUrl: "./pluginViewHost.component.html",
    changeDetection: ChangeDetectionStrategy.OnPush,
    host: { class: "fixed inset-x-0 bottom-0 top-[var(--cc-bars-height,49px)] overflow-auto bg-base-100" }
})
export class PluginViewHostComponent {
    private readonly pluginRuntimeStore = inject(PluginRuntimeStore)
    private readonly pluginViewSessionStore = inject(PluginViewSessionStore)
    private readonly routeParameters = inject(ActivatedRoute).snapshot.paramMap

    readonly pluginId = this.routeParameters.get("pluginId") ?? ""
    readonly viewId = pluginViewIdOf(this.pluginId, this.routeParameters.get("viewId") ?? "")
    readonly isLoaded = inject(PluginRegistryStore).isLoaded
    readonly runningView = computed(() => this.pluginRuntimeStore.runningView(this.viewId))
    readonly problem = signal<string | null>(null)

    private readonly mountPoint = viewChild<ElementRef<HTMLElement>>("mountPoint")
    private session: PluginViewSession | null = null
    private pendingNodePath: string | null = null

    constructor() {
        effect(onCleanup => {
            const runningView = this.runningView()
            const element = this.mountPoint()?.nativeElement
            if (runningView && element) {
                const unmount = untracked(() => this.mount(runningView, element))
                onCleanup(unmount)
            }
        })
        showHandedOverNodeOnArrival(this.viewId, path => this.showNode(path))
    }

    private mount(runningView: RunningView, element: HTMLElement): () => void {
        const session = this.pluginViewSessionStore.create(runningView, element)
        this.session = session
        this.problem.set(null)
        if (this.pendingNodePath !== null) {
            session.showNode(this.pendingNodePath)
            this.pendingNodePath = null
        }
        const unmountView = this.guarded(runningView, "failed to open", () => runningView.view.mount(element, session.api))
        return () => {
            this.guarded(runningView, "failed to close", () => (typeof unmountView === "function" ? unmountView() : undefined))
            session.dispose()
            element.replaceChildren()
            this.session = null
        }
    }

    private showNode(path: string) {
        if (this.session) {
            this.session.showNode(path)
        } else {
            this.pendingNodePath = path
        }
    }

    private guarded<T>(runningView: RunningView, failure: string, action: () => T): T | undefined {
        try {
            return action()
        } catch (error) {
            const name = `${runningView.running.manifest.name}'s view ${runningView.view.label}`
            console.error(`${name} ${failure}`, error)
            this.problem.set(`${name} ${failure}: ${error instanceof Error ? error.message : String(error)}`)
            return undefined
        }
    }
}
