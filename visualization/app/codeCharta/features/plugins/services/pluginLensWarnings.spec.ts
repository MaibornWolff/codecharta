import { ShownFiles } from "./pluginData"
import { pluginLensWarningsOf } from "./pluginLensWarnings"

const shownFiles = {
    mode: "single",
    files: [
        {
            file: { fileName: "map.cc.json" },
            pluginLenses: { report: { dataVersion: 1, nodes: {} }, security: { dataVersion: 1, nodes: {} } }
        }
    ]
} as unknown as ShownFiles

describe("pluginLensWarningsOf", () => {
    it("should warn about the data of a plugin that does not run and about data its plugin finds invalid", () => {
        // Arrange
        const report = {
            name: "Report",
            validateLens: () => ({ lens: null, problems: ["its data version is 1", "data: / must be object"] })
        }

        // Act
        const warnings = pluginLensWarningsOf(shownFiles, pluginId => (pluginId === "report" ? report : null))

        // Assert
        expect(warnings).toEqual([
            "map.cc.json: the data for Report is invalid and stays unused: its data version is 1; data: / must be object",
            "map.cc.json carries data for the plugin security, which is not installed or is turned off."
        ])
    })

    it("should not warn about valid data", () => {
        // Arrange
        const valid = { name: "Plugin", validateLens: () => ({ lens: { dataVersion: 1, nodes: {} }, problems: [] }) }

        // Act
        const warnings = pluginLensWarningsOf(shownFiles, () => valid)

        // Assert
        expect(warnings).toEqual([])
    })
})
