import { describe, expect, it } from "vitest"
import { type MapFile, markersIn, todosLensFileOf } from "./todosLens.mjs"

const MAP: MapFile = {
    meta: { projectName: "Shop" },
    files: [
        {
            id: "root",
            name: "root",
            type: "Folder",
            children: [
                {
                    id: "src",
                    name: "src",
                    type: "Folder",
                    children: [
                        { id: "cart", name: "cart.ts", type: "File" },
                        { id: "price", name: "price.ts", type: "File" },
                        { id: "gone", name: "gone.ts", type: "File" }
                    ]
                },
                { id: "docs", name: "docs", type: "Folder", children: [{ id: "readme", name: "README.md", type: "File" }] }
            ]
        }
    ]
}

const CONTENTS: Record<string, string> = {
    "src/cart.ts": "// TODO: discounts\n// FIXME rounding\n// TODO: taxes",
    "src/price.ts": "export const price = 1",
    "docs/README.md": "No markers, not even TODOS"
}

const readFile = (path: string) => CONTENTS[path] ?? null

describe("markersIn", () => {
    it("should count TODO and FIXME as whole words only", () => {
        // Act
        const markers = markersIn("TODO FIXME TODOS todo XFIXME")

        // Assert
        expect(markers).toEqual({ todos: 1, fixmes: 1 })
    })
})

describe("todosLensFileOf", () => {
    it("should keep only the files with markers under the folders that hold them", () => {
        // Act
        const todos = todosLensFileOf(MAP, readFile)

        // Assert
        expect(todos.meta).toEqual({ projectName: "Shop", apiVersion: "2.1" })
        expect(todos.files).toEqual([
            {
                id: "root",
                name: "root",
                type: "Folder",
                children: [{ id: "src", name: "src", type: "Folder", children: [{ id: "cart", name: "cart.ts", type: "File" }] }]
            }
        ])
    })

    it("should write the markers by node id and the number of files it could read", () => {
        // Act
        const lens = todosLensFileOf(MAP, readFile).lenses["plugin:todos"]

        // Assert
        expect(lens).toEqual({ dataVersion: 1, nodes: { cart: { todos: 2, fixmes: 1 } }, data: { scannedFiles: 3 } })
    })

    it("should keep an empty root when no file carries a marker", () => {
        // Act
        const todos = todosLensFileOf(MAP, () => "clean")

        // Assert
        expect(todos.files).toEqual([{ id: "root", name: "root", type: "Folder", children: [] }])
        expect(todos.lenses["plugin:todos"].nodes).toEqual({})
    })
})
