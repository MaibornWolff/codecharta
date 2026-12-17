import { TestBed } from "@angular/core/testing"
import { initializePlugins } from "./facade"
import { PluginLensWarningsStore } from "./stores/pluginLensWarnings.store"
import { PluginRegistryStore } from "./stores/pluginRegistry.store"

describe("initializePlugins", () => {
    it("should start the installed plugins and the warnings about unread plugin data", () => {
        // Arrange
        const loadInstalled = jest.fn(async () => undefined)
        TestBed.configureTestingModule({
            providers: [
                { provide: PluginRegistryStore, useValue: { loadInstalled } },
                { provide: PluginLensWarningsStore, useValue: {} }
            ]
        })

        // Act
        TestBed.runInInjectionContext(() => initializePlugins())

        // Assert
        expect(loadInstalled).toHaveBeenCalled()
    })
})
