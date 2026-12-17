import { PluginManifest } from "../model/pluginManifest"
import { loadPluginModule } from "./pluginModule"

const manifest: PluginManifest = { id: "report", name: "Report", version: "1.0.0", apiVersion: 1 }
const view = { id: "overview", label: "Report", mount: () => undefined }

describe("loadPluginModule", () => {
    beforeEach(() => {
        URL.createObjectURL = jest.fn(() => "blob:plugin")
        URL.revokeObjectURL = jest.fn()
    })

    it("should import the source as a module and return its default export", async () => {
        // Arrange
        const importModule = jest.fn(async () => ({ default: { views: [view] } }))

        // Act
        const plugin = await loadPluginModule(manifest, "export default {}", importModule)

        // Assert
        expect(plugin.views[0].id).toBe("overview")
        expect(importModule).toHaveBeenCalledWith("blob:plugin")
        expect(URL.revokeObjectURL).toHaveBeenCalledWith("blob:plugin")
    })

    it("should name the plugin when its module fails to run", async () => {
        // Arrange
        const importModule = jest.fn(async () => {
            throw new SyntaxError("Unexpected token")
        })

        // Act & Assert
        await expect(loadPluginModule(manifest, "{", importModule)).rejects.toThrow("Report could not be started: Unexpected token")
        expect(URL.revokeObjectURL).toHaveBeenCalled()
    })

    it.each([
        ["no default export", {}, "Report exports no plugin: its default export has no views."],
        [
            "a view without mount",
            { default: { views: [{ id: "overview", label: "Report" }] } },
            "Report's view overview has no mount function."
        ],
        [
            "a view with an invalid id",
            { default: { views: [{ ...view, id: "Over View" }] } },
            "Report has a view with the invalid id Over View."
        ],
        ["a view without a label", { default: { views: [{ ...view, label: "" }] } }, "Report's view overview has no label."],
        ["two views sharing an id", { default: { views: [view, view] } }, "Report has two views with the id overview."]
    ])("should refuse a module with %s", async (_, module, message) => {
        // Arrange
        const importModule = jest.fn(async () => module)

        // Act & Assert
        await expect(loadPluginModule(manifest, "", importModule)).rejects.toThrow(message)
    })

    it("should import the module from its blob URL by default", async () => {
        // Act & Assert
        await expect(loadPluginModule(manifest, "export default {}")).rejects.toThrow(/^Report could not be started: /)
    })
})
