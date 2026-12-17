import type { PluginData, PluginFile, PluginLens } from "@codecharta/plugin-api"
import type { Markers } from "../producer/todosLens.mjs"

export type TodosLens = PluginLens<Markers, { scannedFiles: number }>

export const SORT_KEYS = ["total", "todos", "fixmes", "path"] as const
export type SortKey = (typeof SORT_KEYS)[number]

export interface TodoRow extends Markers {
    path: string
}

export interface TodoSummary {
    markers: number
    markedFiles: number
    scannedFiles: number
}

export function lensOf(file: PluginFile): TodosLens | null {
    return file.lens as TodosLens | null
}

export function hasTodos(data: PluginData): boolean {
    return data.files.some(file => file.lens !== null)
}

export function sortKeyOf(value: unknown): SortKey {
    return SORT_KEYS.find(key => key === value) ?? "total"
}

/** The files of the map that carry markers, leaving out those the reader's exclude rules take off the map. */
export function todoRowsOf(file: PluginFile, excludedPaths: string[], sortBy: SortKey): TodoRow[] {
    const excluded = new Set(excludedPaths)
    return Object.entries(lensOf(file)?.nodes ?? {})
        .filter(([path]) => !excluded.has(path))
        .map(([path, markers]) => ({ path, ...markers }))
        .sort((first, second) => sortValueOf(second, sortBy) - sortValueOf(first, sortBy) || first.path.localeCompare(second.path))
}

export function summaryOf(file: PluginFile, rows: TodoRow[]): TodoSummary {
    return {
        markers: rows.reduce((sum, row) => sum + row.todos + row.fixmes, 0),
        markedFiles: rows.length,
        scannedFiles: lensOf(file)?.data?.scannedFiles ?? 0
    }
}

function sortValueOf(row: TodoRow, sortBy: SortKey): number {
    switch (sortBy) {
        case "todos":
            return row.todos
        case "fixmes":
            return row.fixmes
        case "path":
            return 0
        default:
            return row.todos + row.fixmes
    }
}
