import { parsePluginManifest } from "./pluginManifest"

const validManifest = {
    id: "report",
    name: "Report",
    version: "1.0.0",
    apiVersion: 1,
    lens: { dataVersion: 1, nodeSchema: { type: "object", properties: { isTest: { type: "boolean" } } } }
}

describe("parsePluginManifest", () => {
    it("should accept a valid manifest", () => {
        // Act
        const manifest = parsePluginManifest(validManifest)

        // Assert
        expect(manifest).toEqual(validManifest)
    })

    it("should reject an id that cannot name a lens", () => {
        // Act & Assert
        expect(() => parsePluginManifest({ ...validManifest, id: "My Report" })).toThrow(/plugin\.json is invalid: \/id must match pattern/)
    })

    it("should reject a manifest missing a required field or declaring its lens with an unknown key", () => {
        // Act & Assert
        expect(() => parsePluginManifest({ ...validManifest, version: undefined })).toThrow(/must have required property 'version'/)
        expect(() => parsePluginManifest({ ...validManifest, lens: { dataVersion: 1, schema: {} } })).toThrow(
            /\/lens must NOT have additional properties/
        )
    })

    it("should accept a manifest carrying a top-level key a newer CodeCharta may know", () => {
        // Act
        const manifest = parsePluginManifest({ ...validManifest, homepage: "https://example.org" })

        // Assert
        expect(manifest.id).toBe("report")
    })

    it("should reject a plugin written for another API version", () => {
        // Act & Assert
        expect(() => parsePluginManifest({ ...validManifest, apiVersion: 2 })).toThrow(
            "Report is written for plugin API 2, but this CodeCharta supports plugin API 1."
        )
    })

    it("should reject a lens schema that is no valid JSON Schema", () => {
        // Arrange
        const manifest = { ...validManifest, lens: { dataVersion: 1, dataSchema: { type: "no-such-type" } } }

        // Act & Assert
        expect(() => parsePluginManifest(manifest)).toThrow(/The lens's dataSchema of Report is no valid JSON Schema/)
    })
})
