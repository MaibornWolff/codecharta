import { Injectable } from "@angular/core"
import { DBSchema, IDBPDatabase, openDB } from "idb"
import { PluginManifest } from "../model/pluginManifest"

const DB_NAME = "CodeChartaPlugins"
const DB_VERSION = 1

export interface InstalledPlugin {
    manifest: PluginManifest
    source: string
    isEnabled: boolean
}

export type PluginSettings = Record<string, unknown>

interface PluginsDB extends DBSchema {
    packages: { key: string; value: InstalledPlugin & { id: string } }
    settings: { key: string; value: { pluginId: string; values: PluginSettings } }
}

/** Kept apart from the session database, so neither one's version migrates the other. */
@Injectable({ providedIn: "root" })
export class PluginsRepo {
    private database: Promise<IDBPDatabase<PluginsDB>> | null = null

    async readAll(): Promise<InstalledPlugin[]> {
        const records = await (await this.open()).getAll("packages")
        return records.map(({ id, ...plugin }) => plugin)
    }

    async save(plugin: InstalledPlugin): Promise<void> {
        await (await this.open()).put("packages", { id: plugin.manifest.id, ...plugin })
    }

    async remove(pluginId: string): Promise<void> {
        const database = await this.open()
        await database.delete("packages", pluginId)
        await database.delete("settings", pluginId)
    }

    async readSettings(pluginId: string): Promise<PluginSettings> {
        const record = await (await this.open()).get("settings", pluginId)
        return record?.values ?? {}
    }

    async saveSettings(pluginId: string, values: PluginSettings): Promise<void> {
        await (await this.open()).put("settings", { pluginId, values })
    }

    private open(): Promise<IDBPDatabase<PluginsDB>> {
        this.database ??= openDB<PluginsDB>(DB_NAME, DB_VERSION, {
            upgrade(database) {
                database.createObjectStore("packages", { keyPath: "id" })
                database.createObjectStore("settings", { keyPath: "pluginId" })
            }
        })
        return this.database
    }
}
