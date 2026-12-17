import type { PluginApi, PluginData, PluginFile, PluginNode } from "@codecharta/plugin-api"
import { vi } from "vitest"
import type { Markers } from "../../producer/todosLens.mjs"

/** A PluginApi holding its data and settings in memory, with handles to play the host's part. */
export function fakePluginApi(initialData: PluginData, initialSettings: Record<string, unknown> = {}) {
    let data = initialData
    const settings = new Map(Object.entries(initialSettings))
    const dataListeners = new Set<(data: PluginData) => void>()
    const settingListeners = new Set<(key: string, value: unknown) => void>()
    const nodeListeners = new Set<(path: string) => void>()
    const listen = <T>(listeners: Set<T>, listener: T) => {
        listeners.add(listener)
        return () => listeners.delete(listener)
    }

    const api = {
        plugin: { id: "todos", version: "1.0.0" },
        data: { current: () => data, onChange: listener => listen(dataListeners, listener) },
        settings: {
            get: <T>(key: string) => settings.get(key) as T | undefined,
            set: (key, value) => {
                settings.set(key, value)
                for (const listener of settingListeners) {
                    listener(key, value)
                }
            },
            onChange: listener => listen(settingListeners, listener)
        },
        navigate: { toView: vi.fn(), onShowNode: listener => listen(nodeListeners, listener) },
        print: vi.fn()
    } satisfies PluginApi

    return {
        api,
        emitData(next: PluginData) {
            data = next
            for (const listener of dataListeners) {
                listener(next)
            }
        },
        showNode(path: string) {
            for (const listener of nodeListeners) {
                listener(path)
            }
        }
    }
}

export function todosFileOf(nodes: Record<string, Markers> | null, scannedFiles = 10): PluginFile {
    const root: PluginNode = { name: "root", path: "/root", type: "Folder", attributes: {}, children: [] }
    return {
        fileName: "shop.cc.json",
        projectName: "Shop",
        root,
        edges: [],
        attributeTypes: { nodes: {}, edges: {} },
        attributeDescriptors: {},
        clusterings: {},
        lens: nodes === null ? null : { dataVersion: 1, nodes, data: { scannedFiles } }
    }
}

export function pluginDataOf(files: PluginFile[], overrides: Partial<PluginData> = {}): PluginData {
    return { mode: "single", files, focusedPath: null, selectedPath: null, excludedPaths: [], ...overrides }
}
