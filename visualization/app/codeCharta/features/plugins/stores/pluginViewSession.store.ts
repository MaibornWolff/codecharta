import { EffectRef, effect, Injectable, Injector, inject, untracked } from "@angular/core"
import { Router } from "@angular/router"
import { linkOfView, pluginViewIdOf, VIEW_IDS, ViewId } from "../../../routing/routePaths"
import { ViewHandoffStore } from "../../../routing/viewHandoff.store"
import { PluginApi, PluginData, PluginDataApi, PluginNavigationApi, PluginSettingsApi } from "../model/pluginApi"
import { printElement } from "../services/printElement"
import { RunningView } from "./pluginRuntime.store"
import { PluginSettingsStore } from "./pluginSettings.store"

type Unsubscribe = () => void
type NodeListener = (path: string) => void

/** What a mounted view is handed, and everything it subscribed to, released together. */
export interface PluginViewSession {
    api: PluginApi
    showNode(path: string): void
    dispose(): void
}

@Injectable({ providedIn: "root" })
export class PluginViewSessionStore {
    private readonly injector = inject(Injector)
    private readonly router = inject(Router)
    private readonly viewHandoffStore = inject(ViewHandoffStore)
    private readonly pluginSettingsStore = inject(PluginSettingsStore)

    create(runningView: RunningView, element: HTMLElement): PluginViewSession {
        const subscriptions = new Set<Unsubscribe>()
        const track = (unsubscribe: Unsubscribe): Unsubscribe => {
            subscriptions.add(unsubscribe)
            return () => {
                unsubscribe()
                subscriptions.delete(unsubscribe)
            }
        }
        const nodeChannel = createNodeChannel()
        const { manifest } = runningView.running
        const api: PluginApi = {
            plugin: { id: manifest.id, version: manifest.version },
            data: this.dataApi(runningView, track),
            settings: settingsApiTracked(this.pluginSettingsStore.apiFor(manifest.id), track),
            navigate: this.navigationApi(manifest.id, nodeChannel, track),
            print: () => printElement(element)
        }
        return {
            api,
            showNode: nodeChannel.send,
            dispose: () => {
                for (const unsubscribe of subscriptions) {
                    unsubscribe()
                }
                subscriptions.clear()
            }
        }
    }

    private dataApi(runningView: RunningView, track: (unsubscribe: Unsubscribe) => Unsubscribe): PluginDataApi {
        const { data } = runningView.running
        return {
            current: () => data(),
            onChange: listener => {
                const watcher = this.watch(() => data(), listener)
                return track(() => watcher.destroy())
            }
        }
    }

    private watch(read: () => PluginData, listener: (data: PluginData) => void): EffectRef {
        let isFirstRun = true
        return effect(
            () => {
                const value = read()
                if (isFirstRun) {
                    isFirstRun = false
                    return
                }
                untracked(() => listener(value))
            },
            { injector: this.injector, manualCleanup: true }
        )
    }

    private navigationApi(
        pluginId: string,
        nodeChannel: NodeChannel,
        track: (unsubscribe: Unsubscribe) => Unsubscribe
    ): PluginNavigationApi {
        return {
            toView: (view, options) => {
                const target: ViewId = (VIEW_IDS as readonly string[]).includes(view) ? (view as ViewId) : pluginViewIdOf(pluginId, view)
                if (options?.path) {
                    this.viewHandoffStore.handOverNode(target, options.path)
                }
                void this.router.navigateByUrl(linkOfView(target))
            },
            onShowNode: listener => track(nodeChannel.listen(listener))
        }
    }
}

interface NodeChannel {
    send(path: string): void
    listen(listener: NodeListener): Unsubscribe
}

/** A node handed over before the view listens is kept until it does, since a jump opens the view first. */
function createNodeChannel(): NodeChannel {
    const listeners = new Set<NodeListener>()
    let pendingPath: string | null = null
    return {
        send: path => {
            if (listeners.size === 0) {
                pendingPath = path
            }
            for (const listener of listeners) {
                listener(path)
            }
        },
        listen: listener => {
            listeners.add(listener)
            if (pendingPath !== null) {
                const path = pendingPath
                pendingPath = null
                listener(path)
            }
            return () => listeners.delete(listener)
        }
    }
}

function settingsApiTracked(settings: PluginSettingsApi, track: (unsubscribe: Unsubscribe) => Unsubscribe): PluginSettingsApi {
    return { ...settings, onChange: listener => track(settings.onChange(listener)) }
}
