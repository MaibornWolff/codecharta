export const LENS_KEY = "plugin:todos"
export const DATA_VERSION = 1

const MARKER = /\b(TODO|FIXME)\b/g

/** @typedef {{ id: string, name: string, type: "File" | "Folder", children?: MapNode[] }} MapNode */
/** @typedef {{ meta?: { projectName?: string }, files: MapNode[] }} MapFile */
/** @typedef {{ todos: number, fixmes: number }} Markers */
/** Reads a file by its path in the map, relative to the repository; null when it cannot be read.
 * @typedef {(path: string) => string | null} ReadFile */

/** @param {string} text
 * @returns {Markers} */
export function markersIn(text) {
    const found = [...text.matchAll(MARKER)].map(match => match[1])
    return { todos: found.filter(marker => marker === "TODO").length, fixmes: found.filter(marker => marker === "FIXME").length }
}

/** The cc.json carrying the TODO markers of the map's files: only the files with a marker, under the folders that hold them.
 * @param {MapFile} map
 * @param {ReadFile} readFile */
export function todosLensFileOf(map, readFile) {
    /** @type {Record<string, Markers>} */
    const nodes = {}
    let scannedFiles = 0

    /** @param {MapNode} node
     * @param {string} path
     * @returns {MapNode | null} */
    function markedTreeOf(node, path) {
        if (node.type === "Folder") {
            const children = (node.children ?? []).flatMap(child => markedTreeOf(child, path ? `${path}/${child.name}` : child.name) ?? [])
            return children.length > 0 ? { id: node.id, name: node.name, type: "Folder", children } : null
        }
        const text = readFile(path)
        if (text === null) {
            return null
        }
        scannedFiles++
        const markers = markersIn(text)
        if (markers.todos + markers.fixmes === 0) {
            return null
        }
        nodes[node.id] = markers
        return { id: node.id, name: node.name, type: "File" }
    }

    const files = map.files.map(root => markedTreeOf(root, "") ?? { id: root.id, name: root.name, type: root.type, children: [] })
    return {
        meta: { projectName: map.meta?.projectName ?? "", apiVersion: "2.1" },
        files,
        lenses: { [LENS_KEY]: { dataVersion: DATA_VERSION, nodes, data: { scannedFiles } } }
    }
}
