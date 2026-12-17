import { signal } from "@angular/core"
import { TestBed } from "@angular/core/testing"
import { Router } from "@angular/router"
import { ViewHandoffStore } from "../../../routing/viewHandoff.store"
import { PluginData } from "../model/pluginApi"
import { RunningView } from "./pluginRuntime.store"
import { PluginSettingsStore } from "./pluginSettings.store"
import { PluginViewSessionStore } from "./pluginViewSession.store"

const dataOf = (focusedPath: string | null): PluginData => ({
    mode: "single",
    files: [],
    focusedPath,
    selectedPath: null,
    excludedPaths: []
})

describe("PluginViewSessionStore", () => {
    const data = signal(dataOf(null))
    const runningView = {
        viewId: "plugin/report/overview",
        view: { id: "overview", label: "Report", mount: jest.fn() },
        running: { manifest: { id: "report", name: "Report", version: "1.2.0", apiVersion: 1 }, plugin: { views: [] }, data }
    } as unknown as RunningView
    let navigateByUrl: jest.Mock
    let settingsListeners: Set<() => void>

    function createSession() {
        return TestBed.inject(PluginViewSessionStore).create(runningView, document.createElement("div"))
    }

    beforeEach(() => {
        data.set(dataOf(null))
        navigateByUrl = jest.fn(async () => true)
        settingsListeners = new Set()
        TestBed.configureTestingModule({
            providers: [
                { provide: Router, useValue: { navigateByUrl } },
                {
                    provide: PluginSettingsStore,
                    useValue: {
                        apiFor: () => ({
                            get: () => "1y",
                            set: jest.fn(),
                            onChange: (listener: () => void) => {
                                settingsListeners.add(listener)
                                return () => settingsListeners.delete(listener)
                            }
                        })
                    }
                }
            ]
        })
    })

    it("should name the plugin and give it the current data and its settings", () => {
        // Act
        const { api } = createSession()

        // Assert
        expect(api.plugin).toEqual({ id: "report", version: "1.2.0" })
        expect(api.data.current()).toEqual(dataOf(null))
        expect(api.settings.get("range")).toBe("1y")
    })

    it("should tell a data listener about changes, not about the data it already has", () => {
        // Arrange
        const { api } = createSession()
        const listener = jest.fn()
        api.data.onChange(listener)
        TestBed.tick()

        // Act
        data.set(dataOf("/root/src"))
        TestBed.tick()

        // Assert
        expect(listener).toHaveBeenCalledTimes(1)
        expect(listener).toHaveBeenCalledWith(dataOf("/root/src"))
    })

    it("should stop telling every listener once the session is disposed", () => {
        // Arrange
        const session = createSession()
        const listener = jest.fn()
        session.api.data.onChange(listener)
        session.api.settings.onChange(jest.fn())
        TestBed.tick()

        // Act
        session.dispose()
        data.set(dataOf("/root/src"))
        TestBed.tick()

        // Assert
        expect(listener).not.toHaveBeenCalled()
        expect(settingsListeners.size).toBe(0)
    })

    it("should open a built-in view or one of the plugin's own views, handing over the node", () => {
        // Arrange
        const { api } = createSession()
        const viewHandoffStore = TestBed.inject(ViewHandoffStore)

        // Act
        api.navigate.toView("metrics", { path: "/root/a.ts" })
        api.navigate.toView("risk")

        // Assert
        expect(navigateByUrl).toHaveBeenNthCalledWith(1, "/")
        expect(navigateByUrl).toHaveBeenNthCalledWith(2, "/plugin/report/risk")
        expect(viewHandoffStore.takeNodeFor("metrics")).toBe("/root/a.ts")
    })

    it("should keep a node shown before the view listens until it does", () => {
        // Arrange
        const session = createSession()
        const listener = jest.fn()

        // Act
        session.showNode("/root/a.ts")
        session.api.navigate.onShowNode(listener)
        session.showNode("/root/b.ts")

        // Assert
        expect(listener.mock.calls).toEqual([["/root/a.ts"], ["/root/b.ts"]])
    })

    it("should print the view's element", () => {
        // Arrange
        const print = jest.spyOn(window, "print").mockImplementation(() => undefined)
        const { api } = createSession()

        // Act
        api.print()

        // Assert
        expect(print).toHaveBeenCalled()
        expect(document.body.classList.contains("cc-printing-plugin")).toBe(true)
        window.dispatchEvent(new Event("afterprint"))
        expect(document.body.classList.contains("cc-printing-plugin")).toBe(false)
    })
})
