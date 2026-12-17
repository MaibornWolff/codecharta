import { effect, Injectable, inject, untracked } from "@angular/core"
import { ToastService } from "../../shared/facade"
import { pluginLensWarningsOf } from "../services/pluginLensWarnings"
import { PluginDataStore } from "./pluginData.store"
import { PluginRegistryStore } from "./pluginRegistry.store"
import { PluginRuntimeStore } from "./pluginRuntime.store"

/** Tells once per warning when a shown map carries plugin data that stays unused. */
@Injectable({ providedIn: "root" })
export class PluginLensWarningsStore {
    private readonly toastService = inject(ToastService)
    private readonly pluginRuntimeStore = inject(PluginRuntimeStore)
    private readonly shownWarnings = new Set<string>()

    constructor() {
        const isLoaded = inject(PluginRegistryStore).isLoaded
        const shownFiles = inject(PluginDataStore).shownFiles
        effect(() => {
            if (!isLoaded()) {
                return
            }
            const warnings = pluginLensWarningsOf(shownFiles(), pluginId => this.pluginRuntimeStore.lensReaderOf(pluginId))
            untracked(() => this.showNew(warnings))
        })
    }

    private showNew(warnings: string[]) {
        for (const warning of warnings) {
            if (!this.shownWarnings.has(warning)) {
                this.shownWarnings.add(warning)
                this.toastService.show(warning, "warning")
            }
        }
    }
}
