import { CCFile, NodeType } from "../../../model/codeCharta.model"
import { FileSelectionState, FileState } from "../../../model/files/files"
import { excludedPathsOf, pluginDataOf, shownFilesOf } from "./pluginData"

function ccFile(fileName: string): CCFile {
    return {
        fileMeta: { fileName, fileChecksum: fileName, projectName: `Project ${fileName}`, apiVersion: "2.1", exportedFileSize: 1 },
        map: {
            name: "root",
            path: "/root",
            type: NodeType.FOLDER,
            attributes: { rloc: 10 },
            children: [{ name: "a.ts", path: "/root/a.ts", type: NodeType.FILE, attributes: { rloc: 10 } }]
        },
        settings: {
            fileSettings: {
                edges: [{ fromNodeName: "/root/a.ts", toNodeName: "/root", attributes: { calls: 2 }, isCyclic: true }],
                attributeTypes: { nodes: {}, edges: {} },
                attributeDescriptors: {},
                blacklist: [],
                markedPackages: [],
                domainWords: {},
                dependencyLevels: {},
                dependencyDeclarations: {},
                clusterings: {
                    owners: {
                        title: "Owners",
                        membership: "weighted",
                        clusters: [{ id: "a", name: "A", members: { "/root/a.ts": 1 } }]
                    }
                },
                pluginLenses: { report: { dataVersion: 1, nodes: { "/root/a.ts": { isTest: true } } } }
            }
        }
    } as CCFile
}

const shown = (fileName: string, selectedAs: FileSelectionState): FileState => ({ file: ccFile(fileName), selectedAs })

describe("pluginData", () => {
    it("should show one map with the paths it was loaded with and its edges' cycle and layer flags", () => {
        // Act
        const shownFiles = shownFilesOf([shown("one.cc.json", FileSelectionState.Partial), shown("off.cc.json", FileSelectionState.None)])

        // Assert
        expect(shownFiles.mode).toBe("single")
        expect(shownFiles.files).toHaveLength(1)
        const { file, pluginLenses } = shownFiles.files[0]
        expect(file.projectName).toBe("Project one.cc.json")
        expect(file.root).toEqual({
            name: "root",
            path: "/root",
            type: "Folder",
            attributes: { rloc: 10 },
            children: [{ name: "a.ts", path: "/root/a.ts", type: "File", attributes: { rloc: 10 } }]
        })
        expect(file.edges).toEqual([
            { fromPath: "/root/a.ts", toPath: "/root", attributes: { calls: 2 }, isCyclic: true, isPointingUpwards: false }
        ])
        expect(pluginLenses.report.nodes).toEqual({ "/root/a.ts": { isTest: true } })
    })

    it("should move every path of maps shown side by side below the map's name, as the map shows them", () => {
        // Act
        const shownFiles = shownFilesOf([shown("one", FileSelectionState.Partial), shown("two", FileSelectionState.Partial)])

        // Assert
        expect(shownFiles.mode).toBe("multiple")
        const [first, second] = shownFiles.files
        expect(first.file.root.children[0].path).toBe("/root/one/a.ts")
        expect(second.file.edges[0]).toEqual({
            fromPath: "/root/two/a.ts",
            toPath: "/root/two",
            attributes: { calls: 2 },
            isCyclic: true,
            isPointingUpwards: false
        })
        expect(second.file.clusterings.owners.clusters[0].members).toEqual({ "/root/two/a.ts": 1 })
        expect(second.pluginLenses.report.nodes).toEqual({ "/root/two/a.ts": { isTest: true } })
    })

    it("should put the reference map first when comparing", () => {
        // Act
        const shownFiles = shownFilesOf([shown("new", FileSelectionState.Comparison), shown("old", FileSelectionState.Reference)])

        // Assert
        expect(shownFiles.mode).toBe("delta")
        expect(shownFiles.files.map(({ file }) => file.fileName)).toEqual(["old", "new"])
        expect(shownFiles.files[1].file.root.children[0].path).toBe("/root/a.ts")
    })

    it("should convert a loaded map only once", () => {
        // Arrange
        const fileStates = [shown("one", FileSelectionState.Partial)]

        // Act
        const first = shownFilesOf(fileStates)
        const second = shownFilesOf([...fileStates])

        // Assert
        expect(second.files[0]).toBe(first.files[0])
    })

    it("should hand each map its plugin's lens along with focus and selection", () => {
        // Arrange
        const shownFiles = shownFilesOf([shown("one", FileSelectionState.Partial)])
        const lensOf = jest.fn((pluginLenses, fileName: string) => ({ ...pluginLenses.report, data: fileName }))

        // Act
        const data = pluginDataOf(shownFiles, lensOf, { focusedPath: "/root", selectedPath: "/root/a.ts", excludedPaths: ["/root/b.ts"] })

        // Assert
        expect(data.files[0].lens).toEqual({ dataVersion: 1, nodes: { "/root/a.ts": { isTest: true } }, data: "one" })
        expect(data.focusedPath).toBe("/root")
        expect(data.selectedPath).toBe("/root/a.ts")
        expect(data.excludedPaths).toEqual(["/root/b.ts"])
        expect(data.mode).toBe("single")
    })

    it("should name the leaves the exclude rules took off the map, and none before the map is decorated", () => {
        // Arrange
        const decoratedMap = {
            name: "root",
            path: "/root",
            type: NodeType.FOLDER,
            attributes: {},
            isExcluded: false,
            children: [
                { name: "a.ts", path: "/root/a.ts", type: NodeType.FILE, attributes: {}, isExcluded: true },
                {
                    name: "src",
                    path: "/root/src",
                    type: NodeType.FOLDER,
                    attributes: {},
                    children: [{ name: "b.ts", path: "/root/src/b.ts", type: NodeType.FILE, attributes: {}, isExcluded: false }]
                }
            ]
        }

        // Act
        const excludedPaths = [excludedPathsOf(decoratedMap), excludedPathsOf(undefined)]

        // Assert
        expect(excludedPaths).toEqual([["/root/a.ts"], []])
    })
})
