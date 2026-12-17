import { signal } from "@angular/core"
import { ActivatedRoute, convertToParamMap } from "@angular/router"
import { render, screen } from "@testing-library/angular"
import { Observable, of, Subject } from "rxjs"
import { ActiveViewStore } from "../../../../routing/activeView.store"
import { ViewHandoffStore } from "../../../../routing/viewHandoff.store"
import { PluginView } from "../../model/pluginApi"
import { PluginRegistryStore } from "../../stores/pluginRegistry.store"
import { PluginRuntimeStore, RunningView } from "../../stores/pluginRuntime.store"
import { PluginViewSessionStore } from "../../stores/pluginViewSession.store"
import { PluginViewHostComponent } from "./pluginViewHost.component"

describe("PluginViewHostComponent", () => {
    let runningView: ReturnType<typeof signal<RunningView | null>>
    let session: { api: object; showNode: jest.Mock; dispose: jest.Mock }

    function runningViewWith(view: Partial<PluginView>): RunningView {
        return {
            viewId: "plugin/report/overview",
            view: { id: "overview", label: "Overview", mount: jest.fn(), ...view },
            running: { manifest: { id: "report", name: "Report", version: "1.0.0", apiVersion: 1 } }
        } as unknown as RunningView
    }

    async function setup({
        isLoaded = true,
        view = null as RunningView | null,
        viewHandoffStore = new ViewHandoffStore(),
        activeView$ = of("plugin/report/overview") as Observable<string>
    } = {}) {
        runningView = signal(view)
        session = { api: { marker: "api" }, showNode: jest.fn(), dispose: jest.fn() }
        jest.spyOn(console, "error").mockImplementation(() => undefined)
        return render(PluginViewHostComponent, {
            providers: [
                {
                    provide: ActivatedRoute,
                    useValue: { snapshot: { paramMap: convertToParamMap({ pluginId: "report", viewId: "overview" }) } }
                },
                { provide: ActiveViewStore, useValue: { activeView$ } },
                { provide: ViewHandoffStore, useValue: viewHandoffStore },
                { provide: PluginRegistryStore, useValue: { isLoaded: signal(isLoaded) } },
                { provide: PluginRuntimeStore, useValue: { runningView: () => runningView() } },
                { provide: PluginViewSessionStore, useValue: { create: jest.fn(() => session) } }
            ]
        })
    }

    it("should tell the plugins are still starting", async () => {
        // Act
        await setup({ isLoaded: false })

        // Assert
        expect(screen.getByTestId("plugin-view-loading")).not.toBeNull()
    })

    it("should name the plugin a view belongs to when it does not run", async () => {
        // Act
        await setup()

        // Assert
        expect(screen.getByTestId("plugin-view-missing").textContent).toContain("the plugin report")
    })

    it("should mount the running view with its API and hand it the node a jump brought along", async () => {
        // Arrange
        const view = runningViewWith({
            mount: jest.fn((element: HTMLElement) => {
                element.textContent = "drawn"
            })
        })
        const viewHandoffStore = new ViewHandoffStore()
        viewHandoffStore.handOverNode("plugin/report/overview", "/root/a.ts")

        // Act
        await setup({ view, viewHandoffStore })

        // Assert
        expect(screen.getByTestId("plugin-view-mount").textContent).toBe("drawn")
        expect(view.view.mount).toHaveBeenCalledWith(screen.getByTestId("plugin-view-mount"), session.api)
        expect(session.showNode).toHaveBeenCalledWith("/root/a.ts")
    })

    it("should unmount the view and clear its element once the plugin stops", async () => {
        // Arrange
        const unmount = jest.fn()
        const { fixture } = await setup({ view: runningViewWith({ mount: jest.fn(() => unmount) }) })

        // Act
        runningView.set(null)
        fixture.detectChanges()

        // Assert
        expect(unmount).toHaveBeenCalled()
        expect(session.dispose).toHaveBeenCalled()
        expect(screen.getByTestId("plugin-view-missing")).not.toBeNull()
    })

    it("should show what went wrong when a view fails to open", async () => {
        // Act
        await setup({
            view: runningViewWith({
                mount: () => {
                    throw new Error("no canvas")
                }
            })
        })

        // Assert
        expect(screen.getByTestId("plugin-view-problem").textContent).toBe("Report's view Overview failed to open: no canvas")
    })

    it("should show what went wrong when a view fails to close, and still clear its element", async () => {
        // Arrange
        const { fixture } = await setup({
            view: runningViewWith({
                mount: element => {
                    element.textContent = "drawn"
                    return () => {
                        throw new Error("still busy")
                    }
                }
            })
        })
        const mountPoint = screen.getByTestId("plugin-view-mount")

        // Act
        runningView.set(runningViewWith({ mount: jest.fn() }))
        fixture.detectChanges()

        // Assert
        expect(mountPoint.textContent).toBe("")
        expect(session.dispose).toHaveBeenCalled()
        expect(console.error).toHaveBeenCalledWith("Report's view Overview failed to close", expect.any(Error))
    })

    it("should hand a node over to the view shown when a jump arrives later", async () => {
        // Arrange
        const view = runningViewWith({ mount: jest.fn() })
        const viewHandoffStore = new ViewHandoffStore()
        const activeView = new Subject<string>()

        // Act
        await setup({ view, viewHandoffStore, activeView$: activeView })
        viewHandoffStore.handOverNode("plugin/report/overview", "/root/b.ts")
        activeView.next("plugin/report/overview")

        // Assert
        expect(session.showNode).toHaveBeenCalledWith("/root/b.ts")
    })

    it("should keep the node of a jump that arrives before the view runs", async () => {
        // Arrange
        const viewHandoffStore = new ViewHandoffStore()
        const activeView = new Subject<string>()
        const { fixture } = await setup({ viewHandoffStore, activeView$: activeView })
        viewHandoffStore.handOverNode("plugin/report/overview", "/root/c.ts")
        activeView.next("plugin/report/overview")

        // Act
        runningView.set(runningViewWith({ mount: jest.fn() }))
        fixture.detectChanges()

        // Assert
        expect(session.showNode).toHaveBeenCalledWith("/root/c.ts")
    })
})
