import { signal } from "@angular/core"
import { TestBed } from "@angular/core/testing"
import { pluginViewIdOf } from "./routePaths"
import { ViewDescriptor } from "./viewDescriptor"
import { ViewRegistryStore } from "./viewRegistry.store"

const pluginView = (viewId: string, tabLabel = viewId): ViewDescriptor => ({
    id: pluginViewIdOf("report", viewId),
    tabLabel,
    tabTitle: tabLabel,
    modeGroupLabel: `${tabLabel} modes`,
    isAvailable: signal(true)
})

describe("ViewRegistryStore", () => {
    let registry: ViewRegistryStore

    beforeEach(() => {
        registry = TestBed.inject(ViewRegistryStore)
    })

    it("should start with the built-in views in tab order", () => {
        // Act
        const ids = registry.views().map(view => view.id)

        // Assert
        expect(ids).toEqual(["metrics", "domain", "dependencies"])
    })

    it("should add registered views after the built-in ones and describe them by id", () => {
        // Act
        registry.register([pluginView("overview"), pluginView("risk")])

        // Assert
        expect(registry.views().map(view => view.id)).toEqual([
            "metrics",
            "domain",
            "dependencies",
            "plugin/report/overview",
            "plugin/report/risk"
        ])
        expect(registry.descriptorOf("plugin/report/risk").tabLabel).toBe("risk")
    })

    it("should replace a view registered again in place", () => {
        // Arrange
        registry.register([pluginView("overview"), pluginView("risk")])

        // Act
        registry.register([pluginView("overview", "Overview v2")])

        // Assert
        expect(registry.views().map(view => view.tabLabel)).toEqual(["Metric", "Domain", "Dependencies", "Overview v2", "risk"])
    })

    it("should remove unregistered views", () => {
        // Arrange
        registry.register([pluginView("overview")])

        // Act
        registry.unregister(["plugin/report/overview"])

        // Assert
        expect(registry.descriptorOf("plugin/report/overview")).toBeUndefined()
        expect(registry.views()).toHaveLength(3)
    })
})
