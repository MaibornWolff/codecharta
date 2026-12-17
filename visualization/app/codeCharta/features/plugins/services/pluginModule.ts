import { CodeChartaPlugin, PluginView } from "../model/pluginApi"
import { PluginManifest } from "../model/pluginManifest"

const VIEW_ID_PATTERN = /^[a-z][a-z0-9-]{0,63}$/

type ImportModule = (url: string) => Promise<unknown>

const importFromUrl: ImportModule = url => import(/* @vite-ignore */ url)

export async function loadPluginModule(
    manifest: PluginManifest,
    source: string,
    importModule: ImportModule = importFromUrl
): Promise<CodeChartaPlugin> {
    const url = URL.createObjectURL(new Blob([source], { type: "text/javascript" }))
    try {
        const module = await importModule(url)
        return checkedPlugin(manifest, (module as { default?: unknown })?.default)
    } catch (error) {
        throw error instanceof PluginShapeError ? error : new Error(`${manifest.name} could not be started: ${messageOf(error)}`)
    } finally {
        URL.revokeObjectURL(url)
    }
}

class PluginShapeError extends Error {}

function checkedPlugin(manifest: PluginManifest, exported: unknown): CodeChartaPlugin {
    const views = (exported as Partial<CodeChartaPlugin>)?.views
    if (!Array.isArray(views)) {
        throw new PluginShapeError(`${manifest.name} exports no plugin: its default export has no views.`)
    }
    const seenIds = new Set<string>()
    for (const view of views) {
        checkView(manifest, view, seenIds)
    }
    return exported as CodeChartaPlugin
}

function checkView(manifest: PluginManifest, view: Partial<PluginView>, seenIds: Set<string>) {
    if (typeof view?.id !== "string" || !VIEW_ID_PATTERN.test(view.id)) {
        throw new PluginShapeError(`${manifest.name} has a view with the invalid id ${view?.id}.`)
    }
    if (seenIds.has(view.id)) {
        throw new PluginShapeError(`${manifest.name} has two views with the id ${view.id}.`)
    }
    seenIds.add(view.id)
    if (typeof view.label !== "string" || view.label === "") {
        throw new PluginShapeError(`${manifest.name}'s view ${view.id} has no label.`)
    }
    if (typeof view.mount !== "function") {
        throw new PluginShapeError(`${manifest.name}'s view ${view.id} has no mount function.`)
    }
}

function messageOf(error: unknown): string {
    return error instanceof Error ? error.message : String(error)
}
