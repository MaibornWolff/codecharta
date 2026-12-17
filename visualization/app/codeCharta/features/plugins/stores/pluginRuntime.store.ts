import { computed, Injectable, inject, Signal, signal } from "@angular/core"
import { pluginViewIdOf, ViewId } from "../../../routing/routePaths"
import { ViewDescriptor } from "../../../routing/viewDescriptor"
import { ViewRegistryStore } from "../../../routing/viewRegistry.store"
import { CodeChartaPlugin, PluginData, PluginView } from "../model/pluginApi"
import { PluginManifest } from "../model/pluginManifest"
import { createPluginLensValidator, PluginLensValidator } from "../services/pluginLensValidation"
import { RunningLensReader } from "../services/pluginLensWarnings"
import { loadPluginModule } from "../services/pluginModule"
import { PluginDataStore } from "./pluginData.store"
import { PluginSettingsStore } from "./pluginSettings.store"

const DEFAULT_JUMP_ICON = "fa-solid fa-puzzle-piece"

export interface RunningPlugin {
    manifest: PluginManifest
    plugin: CodeChartaPlugin
    data: Signal<PluginData>
    validateLens: PluginLensValidator
}

export interface RunningView {
    viewId: ViewId
    running: RunningPlugin
    view: PluginView
}

/** The plugins whose module runs, and the views they add to the app. */
@Injectable({ providedIn: "root" })
export class PluginRuntimeStore {
    private readonly viewRegistryStore = inject(ViewRegistryStore)
    private readonly pluginDataStore = inject(PluginDataStore)
    private readonly pluginSettingsStore = inject(PluginSettingsStore)
    private readonly runningPlugins = signal<ReadonlyMap<string, RunningPlugin>>(new Map())

    private readonly runningViews = computed(() => {
        const views = new Map<ViewId, RunningView>()
        for (const running of this.runningPlugins().values()) {
            for (const view of running.plugin.views) {
                const viewId = pluginViewIdOf(running.manifest.id, view.id)
                views.set(viewId, { viewId, running, view })
            }
        }
        return views
    })

    async start(manifest: PluginManifest, source: string): Promise<void> {
        const plugin = await loadPluginModule(manifest, source)
        await this.pluginSettingsStore.load(
            manifest.id,
            plugin.views.flatMap(view => view.urlSettingKeys ?? [])
        )
        const validateLens = createPluginLensValidator(manifest)
        const running: RunningPlugin = { manifest, plugin, validateLens, data: this.pluginDataStore.dataFor(manifest.id, validateLens) }
        this.stop(manifest.id)
        this.runningPlugins.set(new Map(this.runningPlugins()).set(manifest.id, running))
        this.viewRegistryStore.register(plugin.views.map(view => descriptorOf(running, view)))
    }

    stop(pluginId: string): void {
        const running = this.runningPlugins().get(pluginId)
        if (!running) {
            return
        }
        this.viewRegistryStore.unregister(running.plugin.views.map(view => pluginViewIdOf(pluginId, view.id)))
        const remaining = new Map(this.runningPlugins())
        remaining.delete(pluginId)
        this.runningPlugins.set(remaining)
    }

    isRunning(pluginId: string): boolean {
        return this.runningPlugins().has(pluginId)
    }

    runningView(viewId: ViewId): RunningView | null {
        return this.runningViews().get(viewId) ?? null
    }

    lensReaderOf(pluginId: string): RunningLensReader | null {
        const running = this.runningPlugins().get(pluginId)
        return running ? { name: running.manifest.name, validateLens: running.validateLens } : null
    }
}

function descriptorOf(running: RunningPlugin, view: PluginView): ViewDescriptor {
    return {
        id: pluginViewIdOf(running.manifest.id, view.id),
        tabLabel: view.label,
        tabTitle: view.title ?? view.label,
        modeGroupLabel: `${view.label} modes`,
        jumpTarget: view.jumpTarget && {
            label: `Show in ${view.label}`,
            icon: view.jumpTarget.icon ?? DEFAULT_JUMP_ICON,
            hoverHint: view.jumpTarget.hoverHint ?? `Show this node in ${view.label}`
        },
        isAvailable: computed(() => isAvailable(running, view))
    }
}

function isAvailable(running: RunningPlugin, view: PluginView): boolean {
    if (!view.isAvailable) {
        return true
    }
    try {
        return Boolean(view.isAvailable(running.data()))
    } catch (error) {
        console.error(`${running.manifest.name}'s view ${view.id} failed to tell whether it is available`, error)
        return false
    }
}
