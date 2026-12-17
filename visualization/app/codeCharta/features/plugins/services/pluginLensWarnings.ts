import { ShownFiles } from "./pluginData"
import { PluginLensValidator } from "./pluginLensValidation"

export interface RunningLensReader {
    name: string
    validateLens: PluginLensValidator
}

export function pluginLensWarningsOf(shownFiles: ShownFiles, readerOf: (pluginId: string) => RunningLensReader | null): string[] {
    const warnings: string[] = []
    for (const { file, pluginLenses } of shownFiles.files) {
        for (const [pluginId, lens] of Object.entries(pluginLenses)) {
            const reader = readerOf(pluginId)
            if (reader === null) {
                warnings.push(`${file.fileName} carries data for the plugin ${pluginId}, which is not installed or is turned off.`)
                continue
            }
            const { problems } = reader.validateLens(lens)
            if (problems.length > 0) {
                warnings.push(`${file.fileName}: the data for ${reader.name} is invalid and stays unused: ${problems.join("; ")}`)
            }
        }
    }
    return warnings
}
