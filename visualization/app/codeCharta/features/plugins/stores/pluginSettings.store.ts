import { Injectable, inject } from "@angular/core"
import { QueryParamsService } from "../../../util/queryParameter/queryParams.service"
import { PluginSettingsApi } from "../model/pluginApi"
import { PluginSettings, PluginsRepo } from "../repos/plugins.repo"

type SettingListener = (key: string, value: unknown) => void

interface PluginSettingsEntry {
    values: PluginSettings
    urlKeys: Set<string>
    listeners: Set<SettingListener>
}

/** A plugin's settings, persisted per plugin. The keys its views name are mirrored into the URL, which wins on load. */
@Injectable({ providedIn: "root" })
export class PluginSettingsStore {
    private readonly pluginsRepo = inject(PluginsRepo)
    private readonly queryParamsService = inject(QueryParamsService)
    private readonly entries = new Map<string, PluginSettingsEntry>()

    async load(pluginId: string, urlKeys: readonly string[]): Promise<void> {
        const values = { ...(await this.pluginsRepo.readSettings(pluginId)) }
        for (const key of urlKeys) {
            const fromUrl = this.readFromUrl(pluginId, key)
            if (fromUrl !== undefined) {
                values[key] = fromUrl
            }
        }
        this.entries.set(pluginId, { values, urlKeys: new Set(urlKeys), listeners: new Set() })
    }

    forget(pluginId: string): void {
        this.entries.delete(pluginId)
    }

    apiFor(pluginId: string): PluginSettingsApi {
        return {
            get: <T>(key: string) => this.entryOf(pluginId).values[key] as T | undefined,
            set: (key, value) => this.set(pluginId, key, value),
            onChange: listener => {
                const { listeners } = this.entryOf(pluginId)
                listeners.add(listener)
                return () => listeners.delete(listener)
            }
        }
    }

    private set(pluginId: string, key: string, value: unknown) {
        const entry = this.entryOf(pluginId)
        const { [key]: _replaced, ...otherValues } = entry.values
        entry.values = value === undefined ? otherValues : { ...otherValues, [key]: value }
        void this.pluginsRepo.saveSettings(pluginId, entry.values)
        if (entry.urlKeys.has(key)) {
            this.mirrorToUrl(parameterNameOf(pluginId, key), value)
        }
        for (const listener of entry.listeners) {
            listener(key, value)
        }
    }

    private mirrorToUrl(parameterName: string, value: unknown) {
        if (value === undefined) {
            this.queryParamsService.removeParameter(parameterName)
        } else {
            this.queryParamsService.writeParameter(parameterName, JSON.stringify(value))
        }
    }

    private entryOf(pluginId: string): PluginSettingsEntry {
        let entry = this.entries.get(pluginId)
        if (!entry) {
            entry = { values: {}, urlKeys: new Set(), listeners: new Set() }
            this.entries.set(pluginId, entry)
        }
        return entry
    }

    private readFromUrl(pluginId: string, key: string): unknown {
        const parameter = this.queryParamsService.getParameter(parameterNameOf(pluginId, key))
        if (parameter === null) {
            return undefined
        }
        try {
            return JSON.parse(parameter)
        } catch {
            return parameter
        }
    }
}

function parameterNameOf(pluginId: string, key: string): string {
    return `p.${pluginId}.${key}`
}
