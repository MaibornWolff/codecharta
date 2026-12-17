import { strToU8, zipSync } from "fflate"
import { readPluginPackage } from "./pluginPackage"

const manifest = { id: "report", name: "Report", version: "1.0.0", apiVersion: 1 }
const source = "export default { views: [] }"

function zipOf(files: Record<string, string>): Uint8Array {
    return zipSync(Object.fromEntries(Object.entries(files).map(([name, content]) => [name, strToU8(content)])))
}

describe("readPluginPackage", () => {
    it("should read the manifest and the module from the package root", () => {
        // Arrange
        const bytes = zipOf({ "plugin.json": JSON.stringify(manifest), "index.js": source, "producer/run.sh": "echo" })

        // Act
        const pluginPackage = readPluginPackage(bytes)

        // Assert
        expect(pluginPackage).toEqual({ manifest, source })
    })

    it("should reject a file that is no zip", () => {
        // Act & Assert
        expect(() => readPluginPackage(strToU8("not a zip"))).toThrow("This is no plugin package: it is not a zip file.")
    })

    it("should reject a package without its manifest or module", () => {
        // Act & Assert
        expect(() => readPluginPackage(zipOf({ "index.js": source }))).toThrow("This is no plugin package: plugin.json is missing.")
        expect(() => readPluginPackage(zipOf({ "plugin.json": JSON.stringify(manifest) }))).toThrow(
            "This is no plugin package: index.js is missing."
        )
    })

    it("should reject a manifest that is no JSON", () => {
        // Act & Assert
        expect(() => readPluginPackage(zipOf({ "plugin.json": "{", "index.js": source }))).toThrow("plugin.json is no valid JSON.")
    })
})
