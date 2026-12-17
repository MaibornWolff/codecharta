export const SUPPORTED_PLUGIN_API_VERSION = 1

interface PluginLensDeclaration {
    dataVersion: number
    nodeSchema?: object
    dataSchema?: object
}

export interface PluginManifest {
    id: string
    name: string
    version: string
    apiVersion: number
    description?: string
    lens?: PluginLensDeclaration
}
