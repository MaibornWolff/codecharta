import { TestBed } from "@angular/core/testing"
import { strToU8, zipSync } from "fflate"
import { PluginManifest } from "../model/pluginManifest"
import { InstalledPlugin, PluginsRepo } from "../repos/plugins.repo"
import { PluginRegistryStore } from "./pluginRegistry.store"
import { PluginRuntimeStore } from "./pluginRuntime.store"
import { PluginSettingsStore } from "./pluginSettings.store"

const manifestOf = (id: string, version = "1.0.0"): PluginManifest => ({ id, name: `Plugin ${id}`, version, apiVersion: 1 })

const packageBytes = (manifest: PluginManifest) =>
    zipSync({ "plugin.json": strToU8(JSON.stringify(manifest)), "index.js": strToU8(`// ${manifest.version}`) })

describe("PluginRegistryStore", () => {
    let registry: PluginRegistryStore
    let repo: { readAll: jest.Mock; save: jest.Mock; remove: jest.Mock }
    let runtime: { start: jest.Mock; stop: jest.Mock }
    let settings: { forget: jest.Mock }

    function setup(installed: InstalledPlugin[], folderFiles?: { fileName: string; bytes: Uint8Array }[]) {
        repo = { readAll: jest.fn(async () => installed), save: jest.fn(async () => undefined), remove: jest.fn(async () => undefined) }
        runtime = { start: jest.fn(async () => undefined), stop: jest.fn() }
        settings = { forget: jest.fn() }
        Object.assign(window, {
            codeChartaDesktop: folderFiles && { pluginsFolder: { path: "/plugins", readPluginFiles: async () => folderFiles } }
        })
        TestBed.configureTestingModule({
            providers: [
                { provide: PluginsRepo, useValue: repo },
                { provide: PluginRuntimeStore, useValue: runtime },
                { provide: PluginSettingsStore, useValue: settings }
            ]
        })
        registry = TestBed.inject(PluginRegistryStore)
    }

    afterEach(() => {
        Object.assign(window, { codeChartaDesktop: undefined })
    })

    it("should start the enabled installed plugins and only list the disabled ones", async () => {
        // Arrange
        setup([
            { manifest: manifestOf("report"), source: "report source", isEnabled: true },
            { manifest: manifestOf("idle"), source: "idle source", isEnabled: false }
        ])

        // Act
        await registry.loadInstalled()

        // Assert
        expect(runtime.start).toHaveBeenCalledTimes(1)
        expect(runtime.start).toHaveBeenCalledWith(manifestOf("report"), "report source")
        expect(registry.plugins().map(entry => [entry.manifest.id, entry.origin, entry.isEnabled])).toEqual([
            ["report", "imported", true],
            ["idle", "imported", false]
        ])
        expect(registry.isLoaded()).toBe(true)
    })

    it("should keep the reason a plugin failed to start", async () => {
        // Arrange
        setup([{ manifest: manifestOf("report"), source: "broken", isEnabled: true }])
        runtime.start.mockRejectedValue(new Error("Plugin report could not be started: boom"))

        // Act
        await registry.loadInstalled()

        // Assert
        expect(registry.plugins()[0].problem).toBe("Plugin report could not be started: boom")
    })

    it("should start the desktop folder's plugins unless an imported one has the same id, and list the unreadable files", async () => {
        // Arrange
        setup(
            [{ manifest: manifestOf("report", "2.0.0"), source: "imported", isEnabled: true }],
            [
                { fileName: "report.ccplugin", bytes: packageBytes(manifestOf("report")) },
                { fileName: "security.ccplugin", bytes: packageBytes(manifestOf("security")) },
                { fileName: "broken.ccplugin", bytes: strToU8("no zip") }
            ]
        )

        // Act
        await registry.loadInstalled()

        // Assert
        expect(registry.plugins().map(entry => `${entry.manifest.id} ${entry.manifest.version} ${entry.origin}`)).toEqual([
            "report 2.0.0 imported",
            "security 1.0.0 folder"
        ])
        expect(registry.folderProblems()).toEqual(["broken.ccplugin: This is no plugin package: it is not a zip file."])
    })

    it("should tell which installed version an import replaces", async () => {
        // Arrange
        setup([{ manifest: manifestOf("report"), source: "old", isEnabled: true }])
        await registry.loadInstalled()

        // Act
        const replacing = registry.prepareImport(packageBytes(manifestOf("report", "2.0.0")))
        const adding = registry.prepareImport(packageBytes(manifestOf("security")))

        // Assert
        expect(replacing.replaced).toEqual(manifestOf("report"))
        expect(replacing.pluginPackage.manifest.version).toBe("2.0.0")
        expect(adding.replaced).toBeNull()
    })

    it("should save, enable and start an installed plugin in place of the one it replaces", async () => {
        // Arrange
        setup([{ manifest: manifestOf("report"), source: "old", isEnabled: false }])
        await registry.loadInstalled()

        // Act
        await registry.install({ manifest: manifestOf("report", "2.0.0"), source: "new" })

        // Assert
        expect(repo.save).toHaveBeenCalledWith({ manifest: manifestOf("report", "2.0.0"), source: "new", isEnabled: true })
        expect(runtime.stop).toHaveBeenCalledWith("report")
        expect(runtime.start).toHaveBeenCalledWith(manifestOf("report", "2.0.0"), "new")
        expect(registry.plugins()).toHaveLength(1)
        expect(registry.plugins()[0].isEnabled).toBe(true)
    })

    it("should stop a disabled plugin and start it again when enabled, remembering the choice", async () => {
        // Arrange
        setup([{ manifest: manifestOf("report"), source: "source", isEnabled: true }])
        await registry.loadInstalled()
        runtime.start.mockClear()

        // Act
        await registry.setEnabled("report", false)
        const disabled = registry.plugins()[0].isEnabled
        await registry.setEnabled("report", true)

        // Assert
        expect(disabled).toBe(false)
        expect(runtime.stop).toHaveBeenCalledWith("report")
        expect(runtime.start).toHaveBeenCalledTimes(1)
        expect(repo.save).toHaveBeenLastCalledWith({ manifest: manifestOf("report"), source: "source", isEnabled: true })
    })

    it("should stop, forget and delete a removed plugin", async () => {
        // Arrange
        setup([{ manifest: manifestOf("report"), source: "source", isEnabled: true }])
        await registry.loadInstalled()

        // Act
        await registry.remove("report")

        // Assert
        expect(runtime.stop).toHaveBeenCalledWith("report")
        expect(repo.remove).toHaveBeenCalledWith("report")
        expect(settings.forget).toHaveBeenCalledWith("report")
        expect(registry.plugins()).toEqual([])
    })

    it("should leave a plugin of the desktop folder to the folder", async () => {
        // Arrange
        setup([], [{ fileName: "report.ccplugin", bytes: packageBytes(manifestOf("report")) }])
        await registry.loadInstalled()

        // Act
        await registry.remove("report")
        await registry.setEnabled("report", false)

        // Assert
        expect(repo.remove).not.toHaveBeenCalled()
        expect(repo.save).not.toHaveBeenCalled()
        expect(registry.plugins()).toHaveLength(1)
    })
})
