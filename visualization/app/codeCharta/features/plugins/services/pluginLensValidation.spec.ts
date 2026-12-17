import { PluginManifest } from "../model/pluginManifest"
import { createPluginLensValidator } from "./pluginLensValidation"

const manifest: PluginManifest = {
    id: "report",
    name: "Report",
    version: "1.0.0",
    apiVersion: 1,
    lens: {
        dataVersion: 2,
        nodeSchema: { type: "object", properties: { isTest: { type: "boolean" } }, additionalProperties: false },
        dataSchema: { type: "object", required: ["commits"] }
    }
}

describe("createPluginLensValidator", () => {
    const validate = createPluginLensValidator(manifest)

    it("should pass a lens matching the manifest", () => {
        // Arrange
        const lens = { dataVersion: 2, nodes: { "/root/a.ts": { isTest: true } }, data: { commits: [] } }

        // Act
        const result = validate(lens)

        // Assert
        expect(result).toEqual({ lens, problems: [] })
    })

    it("should give no lens and no problem when the map carries none", () => {
        // Act
        const result = validate(undefined)

        // Assert
        expect(result).toEqual({ lens: null, problems: [] })
    })

    it("should refuse a lens of another data version", () => {
        // Act
        const result = validate({ dataVersion: 1, nodes: {} })

        // Assert
        expect(result).toEqual({ lens: null, problems: ["its data version is 1, but Report 1.0.0 reads data version 2"] })
    })

    it("should name the node whose entry does not match the node schema", () => {
        // Act
        const result = validate({ dataVersion: 2, nodes: { "/root/a.ts": { isTest: "yes" } }, data: { commits: [] } })

        // Assert
        expect(result.lens).toBeNull()
        expect(result.problems).toEqual(["/root/a.ts: /isTest must be boolean"])
    })

    it("should refuse lens-wide data that does not match the data schema", () => {
        // Act
        const result = validate({ dataVersion: 2, nodes: {}, data: {} })

        // Assert
        expect(result.problems).toEqual(["data: / must have required property 'commits'"])
    })

    it("should refuse a part the manifest declares no schema for", () => {
        // Arrange
        const validateWithoutSchemas = createPluginLensValidator({ ...manifest, lens: { dataVersion: 2 } })

        // Act
        const result = validateWithoutSchemas({ dataVersion: 2, nodes: { "/root/a.ts": {} }, data: {} })

        // Assert
        expect(result.problems).toEqual([
            "it carries node entries, which Report does not declare",
            "it carries data, which Report does not declare"
        ])
    })

    it("should refuse any lens for a plugin that declares none", () => {
        // Arrange
        const validateUndeclared = createPluginLensValidator({ ...manifest, lens: undefined })

        // Act
        const result = validateUndeclared({ dataVersion: 1, nodes: {} })

        // Assert
        expect(result).toEqual({ lens: null, problems: ["Report declares no lens"] })
    })

    it("should stop listing node problems after a few", () => {
        // Arrange
        const nodes = Object.fromEntries(Array.from({ length: 10 }, (_, index) => [`/root/${index}.ts`, { isTest: 1 }]))

        // Act
        const result = validate({ dataVersion: 2, nodes, data: { commits: [] } })

        // Assert
        expect(result.problems).toHaveLength(6)
        expect(result.problems[5]).toBe("and 5 more node entries")
    })
})
