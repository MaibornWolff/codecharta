import { strFromU8, Unzipped, unzipSync } from "fflate"
import { PluginManifest } from "../model/pluginManifest"
import { parsePluginManifest } from "./pluginManifest"

const MANIFEST_FILE = "plugin.json"
const MODULE_FILE = "index.js"

export interface PluginPackage {
    manifest: PluginManifest
    source: string
}

export function readPluginPackage(bytes: Uint8Array): PluginPackage {
    const files = unzip(bytes)
    return { manifest: parsePluginManifest(parseJson(fileOf(files, MANIFEST_FILE))), source: fileOf(files, MODULE_FILE) }
}

function unzip(bytes: Uint8Array): Unzipped {
    try {
        return unzipSync(bytes)
    } catch {
        throw new Error("This is no plugin package: it is not a zip file.")
    }
}

function fileOf(files: Unzipped, name: string): string {
    const content = files[name]
    if (content === undefined) {
        throw new Error(`This is no plugin package: ${name} is missing.`)
    }
    return strFromU8(content)
}

function parseJson(content: string): unknown {
    try {
        return JSON.parse(content)
    } catch {
        throw new Error(`${MANIFEST_FILE} is no valid JSON.`)
    }
}
