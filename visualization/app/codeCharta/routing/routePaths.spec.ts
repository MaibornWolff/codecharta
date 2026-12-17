import { isPluginViewId, linkOfView, pluginViewIdOf, viewIdForLink } from "./routePaths"

describe("routePaths", () => {
    it("should link a built-in view by its route path", () => {
        // Act
        const links = [linkOfView("metrics"), linkOfView("domain"), linkOfView("dependencies")]

        // Assert
        expect(links).toEqual(["/", "/domain", "/dependencies"])
    })

    it("should link a plugin view below the plugin route", () => {
        // Arrange
        const view = pluginViewIdOf("report", "overview")

        // Act
        const link = linkOfView(view)

        // Assert
        expect(view).toBe("plugin/report/overview")
        expect(link).toBe("/plugin/report/overview")
    })

    it("should recognise a plugin view's link, also with a query string", () => {
        // Act
        const view = viewIdForLink("/plugin/report/overview?file=map.cc.json")

        // Assert
        expect(view).toBe("plugin/report/overview")
        expect(isPluginViewId(view)).toBe(true)
    })

    it("should recognise a built-in view's link and fall back to the metrics view for an unknown one", () => {
        // Act
        const views = [viewIdForLink("/domain?file=map.cc.json"), viewIdForLink("/unknown"), viewIdForLink("/plugin/only-plugin")]

        // Assert
        expect(views).toEqual(["domain", "metrics", "metrics"])
    })

    it("should tell a built-in view id from a plugin view id", () => {
        // Act
        const results = [isPluginViewId("dependencies"), isPluginViewId("plugin/report/overview"), isPluginViewId("plugin/report")]

        // Assert
        expect(results).toEqual([false, true, false])
    })
})
