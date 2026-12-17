import { mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs"
import { tmpdir } from "node:os"
import { join } from "node:path"
import { gunzipSync, gzipSync } from "node:zlib"
import { afterEach, beforeEach, describe, expect, it } from "vitest"
import { run } from "./todos-producer.mjs"

const MAP = {
    meta: { projectName: "Shop" },
    files: [{ id: "root", name: "root", type: "Folder", children: [{ id: "cart", name: "cart.ts", type: "File" }] }]
}

describe("todos-producer", () => {
    let folder: string

    beforeEach(() => {
        folder = mkdtempSync(join(tmpdir(), "todos-producer-"))
        mkdirSync(join(folder, "repo"))
        writeFileSync(join(folder, "repo", "cart.ts"), "// TODO: discounts")
        writeFileSync(join(folder, "map.cc.json.gz"), gzipSync(JSON.stringify(MAP)))
    })

    afterEach(() => rmSync(folder, { recursive: true }))

    it("should read a gzipped map and the repository and write the lens gzipped", () => {
        // Arrange
        const output = join(folder, "todos.cc.json.gz")

        // Act
        const result = run([join(folder, "map.cc.json.gz"), "--repo", join(folder, "repo"), "-o", output])

        // Assert
        expect(result).toEqual({ exitCode: 0, text: `Wrote ${output}` })
        const lens = JSON.parse(gunzipSync(readFileSync(output)).toString()).lenses["plugin:todos"]
        expect(lens.nodes).toEqual({ cart: { todos: 1, fixmes: 0 } })
    })

    it("should print the lens file without an output", () => {
        // Arrange
        writeFileSync(join(folder, "map.cc.json"), JSON.stringify(MAP))

        // Act
        const result = run([join(folder, "map.cc.json"), "--repo", join(folder, "repo")])

        // Assert
        expect(result.exitCode).toBe(0)
        expect(JSON.parse(result.text).lenses["plugin:todos"].data).toEqual({ scannedFiles: 1 })
    })

    it("should show the usage on help, and fail with it on a missing map or an unknown option", () => {
        // Act
        const results = [run(["-h"]), run([]), run(["map.cc.json", "--size"])]

        // Assert
        expect(results.map(result => result.exitCode)).toEqual([0, 1, 1])
        expect(results.every(result => result.text.startsWith("Usage:"))).toBe(true)
    })

    it("should skip the files it cannot read", () => {
        // Act
        const result = run([join(folder, "map.cc.json.gz"), "--repo", join(folder, "missing")])

        // Assert
        expect(JSON.parse(result.text).lenses["plugin:todos"]).toEqual({ dataVersion: 1, nodes: {}, data: { scannedFiles: 0 } })
    })
})
