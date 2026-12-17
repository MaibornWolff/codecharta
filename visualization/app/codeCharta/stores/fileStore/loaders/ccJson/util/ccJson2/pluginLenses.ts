import { CcJson2, PLUGIN_LENS_PREFIX, PluginLensWire } from "../../../../../../model/ccjson2.model"
import { PluginLensData, PluginLensesData } from "../../../../../../model/codeCharta.model"

export function mapPluginLenses(file: CcJson2, idToPath: Record<string, string>): PluginLensesData {
    const pluginLenses: PluginLensesData = {}
    for (const [lensName, lens] of Object.entries(file.lenses)) {
        if (lensName.startsWith(PLUGIN_LENS_PREFIX)) {
            pluginLenses[lensName.slice(PLUGIN_LENS_PREFIX.length)] = mapPluginLens(lens as PluginLensWire, idToPath)
        }
    }
    return pluginLenses
}

function mapPluginLens(lens: PluginLensWire, idToPath: Record<string, string>): PluginLensData {
    const nodes: Record<string, unknown> = {}
    for (const [nodeId, entry] of Object.entries(lens.nodes ?? {})) {
        const path = idToPath[nodeId]
        if (path !== undefined) {
            nodes[path] = entry
        }
    }
    return lens.data === undefined ? { dataVersion: lens.dataVersion, nodes } : { dataVersion: lens.dataVersion, nodes, data: lens.data }
}
