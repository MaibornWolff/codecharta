import { CcJson2 } from "../../../../../../model/ccjson2.model"
import { mapPluginLenses } from "./pluginLenses"

function fileWithLenses(lenses: CcJson2["lenses"]): CcJson2 {
    return {
        meta: { projectName: "p", apiVersion: "2.1", checksum: "c" },
        files: [{ id: "root-id", name: "root", type: "Folder", children: [] }],
        lenses
    } as CcJson2
}

describe("mapPluginLenses", () => {
    const idToPath = { "file-id": "/root/a.ts" }

    it("should key each plugin lens by its plugin id and re-key its nodes from node id to node path", () => {
        // Arrange
        const file = fileWithLenses({
            "plugin:report": { dataVersion: 2, nodes: { "file-id": { isTest: true } }, data: { commits: [] } }
        })

        // Act
        const pluginLenses = mapPluginLenses(file, idToPath)

        // Assert
        expect(pluginLenses).toEqual({
            report: { dataVersion: 2, nodes: { "/root/a.ts": { isTest: true } }, data: { commits: [] } }
        })
    })

    it("should drop a node entry whose node id does not resolve to a path", () => {
        // Arrange
        const file = fileWithLenses({ "plugin:report": { dataVersion: 1, nodes: { unknown: { isTest: true } } } })

        // Act
        const pluginLenses = mapPluginLenses(file, idToPath)

        // Assert
        expect(pluginLenses.report.nodes).toEqual({})
    })

    it("should leave out the data of a lens that carries none and ignore the core lenses", () => {
        // Arrange
        const file = fileWithLenses({
            metrics: { attributes: {}, attributeTypes: {}, attributeDescriptors: {} },
            "plugin:report": { dataVersion: 1 }
        })

        // Act
        const pluginLenses = mapPluginLenses(file, idToPath)

        // Assert
        expect(pluginLenses).toEqual({ report: { dataVersion: 1, nodes: {} } })
    })
})
