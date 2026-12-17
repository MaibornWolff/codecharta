import { Injectable, inject, signal } from "@angular/core"
import { PluginManifest } from "../model/pluginManifest"
import { InstalledPlugin, PluginsRepo } from "../repos/plugins.repo"
import { desktopPluginsFolder } from "../services/desktopPluginsFolder"
import { PluginPackage, readPluginPackage } from "../services/pluginPackage"
import { PluginRuntimeStore } from "./pluginRuntime.store"
import { PluginSettingsStore } from "./pluginSettings.store"

export type PluginOrigin = "imported" | "folder"

export interface PluginEntry {
    manifest: PluginManifest
    origin: PluginOrigin
    isEnabled: boolean
    problem: string | null
}

export interface PluginImport {
    pluginPackage: PluginPackage
    replaced: PluginManifest | null
}

/** The installed plugins: imported ones kept in IndexedDB, and on the desktop those in the plugins folder. */
@Injectable({ providedIn: "root" })
export class PluginRegistryStore {
    private readonly pluginsRepo = inject(PluginsRepo)
    private readonly pluginRuntimeStore = inject(PluginRuntimeStore)
    private readonly pluginSettingsStore = inject(PluginSettingsStore)
    private readonly sources = new Map<string, string>()
    private readonly entries = signal<readonly PluginEntry[]>([])
    private readonly loaded = signal(false)
    private readonly folderProblemList = signal<readonly string[]>([])

    readonly plugins = this.entries.asReadonly()
    readonly isLoaded = this.loaded.asReadonly()
    readonly folderProblems = this.folderProblemList.asReadonly()

    async loadInstalled(): Promise<void> {
        const imported = await this.pluginsRepo.readAll()
        for (const plugin of imported) {
            await this.add(plugin, "imported")
        }
        for (const pluginPackage of await this.readFolderPackages()) {
            if (!this.sources.has(pluginPackage.manifest.id)) {
                await this.add({ ...pluginPackage, isEnabled: true }, "folder")
            }
        }
        this.loaded.set(true)
    }

    prepareImport(bytes: Uint8Array): PluginImport {
        const pluginPackage = readPluginPackage(bytes)
        const replaced = this.entryOf(pluginPackage.manifest.id)?.manifest ?? null
        return { pluginPackage, replaced }
    }

    async install({ manifest, source }: PluginPackage): Promise<void> {
        const plugin: InstalledPlugin = { manifest, source, isEnabled: true }
        await this.pluginsRepo.save(plugin)
        this.pluginRuntimeStore.stop(manifest.id)
        this.entries.set(this.entries().filter(entry => entry.manifest.id !== manifest.id))
        await this.add(plugin, "imported")
    }

    async setEnabled(pluginId: string, isEnabled: boolean): Promise<void> {
        const entry = this.entryOf(pluginId)
        const source = this.sources.get(pluginId)
        if (!entry || source === undefined || entry.origin !== "imported") {
            return
        }
        await this.pluginsRepo.save({ manifest: entry.manifest, source, isEnabled })
        this.update(pluginId, { isEnabled, problem: null })
        if (isEnabled) {
            await this.run(entry.manifest, source)
        } else {
            this.pluginRuntimeStore.stop(pluginId)
        }
    }

    async remove(pluginId: string): Promise<void> {
        if (this.entryOf(pluginId)?.origin !== "imported") {
            return
        }
        this.pluginRuntimeStore.stop(pluginId)
        await this.pluginsRepo.remove(pluginId)
        this.pluginSettingsStore.forget(pluginId)
        this.sources.delete(pluginId)
        this.entries.set(this.entries().filter(entry => entry.manifest.id !== pluginId))
    }

    private async add(plugin: InstalledPlugin, origin: PluginOrigin): Promise<void> {
        this.sources.set(plugin.manifest.id, plugin.source)
        this.entries.set([...this.entries(), { manifest: plugin.manifest, origin, isEnabled: plugin.isEnabled, problem: null }])
        if (plugin.isEnabled) {
            await this.run(plugin.manifest, plugin.source)
        }
    }

    private async run(manifest: PluginManifest, source: string): Promise<void> {
        try {
            await this.pluginRuntimeStore.start(manifest, source)
        } catch (error) {
            this.update(manifest.id, { problem: error instanceof Error ? error.message : String(error) })
        }
    }

    private async readFolderPackages(): Promise<PluginPackage[]> {
        const folder = desktopPluginsFolder()
        if (!folder) {
            return []
        }
        const packages: PluginPackage[] = []
        const problems: string[] = []
        for (const { fileName, bytes } of await folder.readPluginFiles()) {
            try {
                packages.push(readPluginPackage(bytes))
            } catch (error) {
                problems.push(`${fileName}: ${error instanceof Error ? error.message : String(error)}`)
            }
        }
        this.folderProblemList.set(problems)
        return packages
    }

    private entryOf(pluginId: string): PluginEntry | undefined {
        return this.entries().find(entry => entry.manifest.id === pluginId)
    }

    private update(pluginId: string, change: Partial<PluginEntry>): void {
        this.entries.set(this.entries().map(entry => (entry.manifest.id === pluginId ? { ...entry, ...change } : entry)))
    }
}
