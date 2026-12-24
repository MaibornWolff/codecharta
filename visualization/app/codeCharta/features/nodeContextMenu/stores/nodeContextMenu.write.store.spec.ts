import { TestBed } from "@angular/core/testing"
import { Action, Store } from "@ngrx/store"
import { FlattenedNode, NodeType } from "../../../model/codeCharta.model"
import { flattenedNodes } from "../../../stores/sharedView/store/flattenedNodes/flattenedNodes.reducer"
import { NodeContextMenuWriteStore } from "./nodeContextMenu.write.store"

describe("NodeContextMenuWriteStore", () => {
    const node = { path: "/root/app/a,b.ts", type: NodeType.FILE }
    const otherRule: FlattenedNode = { path: "/root/app/c.ts", nodeType: NodeType.FILE }

    function setup(initialRules: FlattenedNode[]) {
        let rules = initialRules
        const store = {
            dispatch: (action: Action) => {
                rules = flattenedNodes(rules, action)
            }
        }
        TestBed.configureTestingModule({ providers: [{ provide: Store, useValue: store }] })
        return { writeStore: TestBed.inject(NodeContextMenuWriteStore), currentRules: () => rules }
    }

    it("should remove the rule it added for a node with a comma in its name", () => {
        // Arrange
        const { writeStore, currentRules } = setup([otherRule])
        writeStore.flattenNode(node)

        // Act
        writeStore.unflattenNode(node)

        // Assert
        expect(currentRules()).toEqual([otherRule])
    })

    it("should remove a rule that an earlier version stored with an unescaped comma", () => {
        // Arrange
        const { writeStore, currentRules } = setup([{ path: node.path, nodeType: node.type }, otherRule])

        // Act
        writeStore.unflattenNode(node)

        // Assert
        expect(currentRules()).toEqual([otherRule])
    })
})
