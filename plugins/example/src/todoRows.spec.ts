import { describe, expect, it } from "vitest"
import { pluginDataOf, todosFileOf } from "./testing/fakePluginApi.ts"
import { hasTodos, sortKeyOf, summaryOf, todoRowsOf } from "./todoRows.ts"

const FILE = todosFileOf({
    "/root/src/cart.ts": { todos: 1, fixmes: 2 },
    "/root/src/order.ts": { todos: 3, fixmes: 0 },
    "/root/src/price.ts": { todos: 0, fixmes: 3 }
})

describe("todoRowsOf", () => {
    it("should list the files with the most markers first and break ties by path", () => {
        // Act
        const rows = todoRowsOf(FILE, [], "total")

        // Assert
        expect(rows.map(row => row.path)).toEqual(["/root/src/cart.ts", "/root/src/order.ts", "/root/src/price.ts"])
    })

    it("should sort by the chosen marker or by path", () => {
        // Act
        const byFixmes = todoRowsOf(FILE, [], "fixmes").map(row => row.path)
        const byPath = todoRowsOf(FILE, [], "path").map(row => row.path)

        // Assert
        expect(byFixmes).toEqual(["/root/src/price.ts", "/root/src/cart.ts", "/root/src/order.ts"])
        expect(byPath).toEqual(["/root/src/cart.ts", "/root/src/order.ts", "/root/src/price.ts"])
    })

    it("should leave out the files the exclude rules take off the map", () => {
        // Act
        const rows = todoRowsOf(FILE, ["/root/src/order.ts"], "todos")

        // Assert
        expect(rows).toEqual([
            { path: "/root/src/cart.ts", todos: 1, fixmes: 2 },
            { path: "/root/src/price.ts", todos: 0, fixmes: 3 }
        ])
    })
})

describe("summaryOf", () => {
    it("should count the markers and the files that carry them against the scanned files", () => {
        // Arrange
        const rows = todoRowsOf(FILE, [], "total")

        // Act
        const summary = summaryOf(FILE, rows)

        // Assert
        expect(summary).toEqual({ markers: 9, markedFiles: 3, scannedFiles: 10 })
    })
})

describe("hasTodos", () => {
    it("should offer the view only when a shown map carries the lens", () => {
        // Act
        const withLens = hasTodos(pluginDataOf([todosFileOf(null), FILE]))
        const withoutLens = hasTodos(pluginDataOf([todosFileOf(null)]))

        // Assert
        expect(withLens).toBe(true)
        expect(withoutLens).toBe(false)
    })
})

describe("sortKeyOf", () => {
    it("should fall back to the total for a missing or unknown setting", () => {
        // Act
        const keys = [sortKeyOf("fixmes"), sortKeyOf(undefined), sortKeyOf("size")]

        // Assert
        expect(keys).toEqual(["fixmes", "total", "total"])
    })
})
