import { signal } from "@angular/core"
import { TestBed } from "@angular/core/testing"
import { ViewRegistryStore } from "../../../routing/viewRegistry.store"
import { CodeChartaPlugin, PluginData } from "../model/pluginApi"
import { PluginManifest } from "../model/pluginManifest"
import { loadPluginModule } from "../services/pluginModule"
import { PluginDataStore } from "./pluginData.store"
import { PluginRuntimeStore } from "./pluginRuntime.store"
import { PluginSettingsStore } from "./pluginSettings.store"

jest.mock("../services/pluginModule", () => ({ loadPluginModule: jest.fn() }))

const manifest: PluginManifest = { id: "report", name: "Report", version: "1.0.0", apiVersion: 1 }
const emptyData: PluginData = { mode: "single", files: [], focusedPath: null, selectedPath: null, excludedPaths: [] }

describe("PluginRuntimeStore", () => {
    let runtime: PluginRuntimeStore
    let viewRegistry: ViewRegistryStore
    let settings: { load: jest.Mock }

    function startWith(plugin: CodeChartaPlugin) {
        jest.mocked(loadPluginModule).mockResolvedValue(plugin)
        return runtime.start(manifest, "source")
    }

    beforeEach(() => {
        settings = { load: jest.fn(async () => undefined) }
        TestBed.configureTestingModule({
            providers: [
                { provide: PluginSettingsStore, useValue: settings },
                { provide: PluginDataStore, useValue: { dataFor: () => signal(emptyData) } }
            ]
        })
        runtime = TestBed.inject(PluginRuntimeStore)
        viewRegistry = TestBed.inject(ViewRegistryStore)
    })

    it("should add a started plugin's views as tabs with a jump target where they ask for one", async () => {
        // Act
        await startWith({
            views: [
                { id: "overview", label: "Report", jumpTarget: {}, urlSettingKeys: ["range"], mount: jest.fn() },
                {
                    id: "risk",
                    label: "Risk",
                    title: "Risky files",
                    jumpTarget: { icon: "fa-solid fa-fire", hoverHint: "Explain" },
                    mount: jest.fn()
                }
            ]
        })

        // Assert
        const overview = viewRegistry.descriptorOf("plugin/report/overview")
        expect(overview).toEqual(expect.objectContaining({ tabLabel: "Report", tabTitle: "Report", modeGroupLabel: "Report modes" }))
        expect(overview.jumpTarget).toEqual({
            label: "Show in Report",
            icon: "fa-solid fa-puzzle-piece",
            hoverHint: "Show this node in Report"
        })
        expect(viewRegistry.descriptorOf("plugin/report/risk").jumpTarget).toEqual({
            label: "Show in Risk",
            icon: "fa-solid fa-fire",
            hoverHint: "Explain"
        })
        expect(settings.load).toHaveBeenCalledWith("report", ["range"])
        expect(runtime.isRunning("report")).toBe(true)
        expect(runtime.runningView("plugin/report/risk").view.label).toBe("Risk")
    })

    it("should ask a view whether it is available, and count a view that throws as unavailable", async () => {
        // Arrange
        jest.spyOn(console, "error").mockImplementation(() => undefined)

        // Act
        await startWith({
            views: [
                { id: "always", label: "Always", mount: jest.fn() },
                { id: "never", label: "Never", isAvailable: data => data.files.length > 0, mount: jest.fn() },
                {
                    id: "broken",
                    label: "Broken",
                    isAvailable: () => {
                        throw new Error("boom")
                    },
                    mount: jest.fn()
                }
            ]
        })

        // Assert
        const availability = ["always", "never", "broken"].map(id => viewRegistry.descriptorOf(`plugin/report/${id}`).isAvailable())
        expect(availability).toEqual([true, false, false])
        expect(console.error).toHaveBeenCalled()
    })

    it("should take a stopped plugin's views away", async () => {
        // Arrange
        await startWith({ views: [{ id: "overview", label: "Report", mount: jest.fn() }] })

        // Act
        runtime.stop("report")

        // Assert
        expect(viewRegistry.descriptorOf("plugin/report/overview")).toBeUndefined()
        expect(runtime.runningView("plugin/report/overview")).toBeNull()
        expect(runtime.lensReaderOf("report")).toBeNull()
    })

    it("should replace the views of a plugin started again", async () => {
        // Arrange
        await startWith({ views: [{ id: "overview", label: "Report", mount: jest.fn() }] })

        // Act
        await startWith({ views: [{ id: "summary", label: "Summary", mount: jest.fn() }] })

        // Assert
        expect(viewRegistry.views().map(view => view.id)).toEqual(["metrics", "domain", "dependencies", "plugin/report/summary"])
        expect(runtime.lensReaderOf("report").name).toBe("Report")
    })
})
