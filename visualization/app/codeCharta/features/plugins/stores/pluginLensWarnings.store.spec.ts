import { signal } from "@angular/core"
import { TestBed } from "@angular/core/testing"
import { ToastService } from "../../shared/facade"
import { ShownFiles } from "../services/pluginData"
import { PluginDataStore } from "./pluginData.store"
import { PluginLensWarningsStore } from "./pluginLensWarnings.store"
import { PluginRegistryStore } from "./pluginRegistry.store"
import { PluginRuntimeStore } from "./pluginRuntime.store"

const shownFilesWith = (fileName: string): ShownFiles =>
    ({ mode: "single", files: [{ file: { fileName }, pluginLenses: { report: { dataVersion: 1, nodes: {} } } }] }) as unknown as ShownFiles

describe("PluginLensWarningsStore", () => {
    const isLoaded = signal(false)
    const shownFiles = signal(shownFilesWith("map.cc.json"))
    let show: jest.Mock

    beforeEach(() => {
        isLoaded.set(false)
        shownFiles.set(shownFilesWith("map.cc.json"))
        show = jest.fn()
        TestBed.configureTestingModule({
            providers: [
                { provide: ToastService, useValue: { show } },
                { provide: PluginRegistryStore, useValue: { isLoaded } },
                { provide: PluginDataStore, useValue: { shownFiles } },
                { provide: PluginRuntimeStore, useValue: { lensReaderOf: () => null } }
            ]
        })
        TestBed.inject(PluginLensWarningsStore)
    })

    it("should wait for the installed plugins before warning about data no plugin reads", () => {
        // Act
        TestBed.tick()
        const warnedBeforeLoad = show.mock.calls.length
        isLoaded.set(true)
        TestBed.tick()

        // Assert
        expect(warnedBeforeLoad).toBe(0)
        expect(show).toHaveBeenCalledWith(
            "map.cc.json carries data for the plugin report, which is not installed or is turned off.",
            "warning"
        )
    })

    it("should warn about the same data only once", () => {
        // Arrange
        isLoaded.set(true)
        TestBed.tick()

        // Act
        shownFiles.set(shownFilesWith("map.cc.json"))
        TestBed.tick()
        shownFiles.set(shownFilesWith("other.cc.json"))
        TestBed.tick()

        // Assert
        expect(show).toHaveBeenCalledTimes(2)
    })
})
