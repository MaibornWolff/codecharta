import { TestBed } from "@angular/core/testing"
import { MockStore, provideMockStore } from "@ngrx/store/testing"
import { CCFile, CodeMapNode, NodeType } from "../../../model/codeCharta.model"
import { FileSelectionState } from "../../../model/files/files"
import { accumulatedDataSelector } from "../../../renderer/renderModel/renderModel.facade"
import { visibleFileStatesSelector } from "../../../stores/fileStore/fileStore.facade"
import { currentFocusedNodePathSelector, selectedNodePathSelector } from "../../../stores/sharedView/sharedView.read.facade"
import { PluginDataStore } from "./pluginData.store"

const file = {
    fileMeta: { fileName: "map", fileChecksum: "c", projectName: "P", apiVersion: "2.1", exportedFileSize: 1 },
    map: { name: "root", path: "/root", type: NodeType.FOLDER, attributes: {} },
    settings: {
        fileSettings: {
            edges: [],
            attributeTypes: { nodes: {}, edges: {} },
            attributeDescriptors: {},
            clusterings: {},
            pluginLenses: { report: { dataVersion: 1, nodes: {} } }
        }
    }
} as unknown as CCFile

function decoratedMapExcluding(...excludedNames: string[]): { unifiedMapNode: CodeMapNode; unifiedFileMeta: undefined } {
    const leaf = (name: string) => ({
        name,
        path: `/root/${name}`,
        type: NodeType.FILE,
        attributes: {},
        isExcluded: excludedNames.includes(name)
    })
    return {
        unifiedMapNode: { name: "root", path: "/root", type: NodeType.FOLDER, attributes: {}, children: [leaf("a.ts"), leaf("b.ts")] },
        unifiedFileMeta: undefined
    }
}

describe("PluginDataStore", () => {
    let store: MockStore

    beforeEach(() => {
        TestBed.configureTestingModule({
            providers: [
                provideMockStore({
                    selectors: [
                        { selector: visibleFileStatesSelector, value: [{ file, selectedAs: FileSelectionState.Partial }] },
                        { selector: currentFocusedNodePathSelector, value: undefined },
                        { selector: selectedNodePathSelector, value: undefined },
                        { selector: accumulatedDataSelector, value: decoratedMapExcluding() }
                    ]
                })
            ]
        })
        store = TestBed.inject(MockStore)
    })

    it("should give a plugin its validated lens and neither focus nor selection when there are none", () => {
        // Arrange
        const validate = jest.fn(lens => ({ lens: lens ? { ...lens, data: "checked" } : null, problems: [] }))

        // Act
        const data = TestBed.inject(PluginDataStore).dataFor("report", validate)()

        // Assert
        expect(data.files[0].lens).toEqual({ dataVersion: 1, nodes: {}, data: "checked" })
        expect(data.focusedPath).toBeNull()
        expect(data.selectedPath).toBeNull()
    })

    it("should not validate a map's lens again when only the focus changes", () => {
        // Arrange
        const validate = jest.fn(() => ({ lens: null, problems: [] }))
        const data = TestBed.inject(PluginDataStore).dataFor("report", validate)
        data()

        // Act
        currentFocusedNodePathSelector.setResult("/root")
        store.refreshState()
        const focusedData = data()

        // Assert
        expect(focusedData.focusedPath).toBe("/root")
        expect(validate).toHaveBeenCalledTimes(1)
    })

    it("should tell the plugin which files the exclude rules take off the map", () => {
        // Arrange
        const data = TestBed.inject(PluginDataStore).dataFor("report", () => ({ lens: null, problems: [] }))
        const unexcluded = data().excludedPaths

        // Act
        accumulatedDataSelector.setResult(decoratedMapExcluding("b.ts"))
        store.refreshState()

        // Assert
        expect(unexcluded).toEqual([])
        expect(data().excludedPaths).toEqual(["/root/b.ts"])
    })

    it("should leave the plugin's data alone when the map is decorated again with the same files excluded", () => {
        // Arrange
        accumulatedDataSelector.setResult(decoratedMapExcluding("a.ts"))
        store.refreshState()
        const data = TestBed.inject(PluginDataStore).dataFor("report", () => ({ lens: null, problems: [] }))
        const before = data()

        // Act
        accumulatedDataSelector.setResult(decoratedMapExcluding("a.ts"))
        store.refreshState()

        // Assert
        expect(data()).toBe(before)
    })

    it("should ask the plugin about a map without its lens", () => {
        // Arrange
        const validate = jest.fn(() => ({ lens: null, problems: [] }))

        // Act
        const data = TestBed.inject(PluginDataStore).dataFor("security", validate)()

        // Assert
        expect(data.files[0].lens).toBeNull()
        expect(validate).toHaveBeenCalledWith(undefined)
    })
})
