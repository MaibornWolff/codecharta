import { inject } from "@angular/core"
import { PluginLensWarningsStore } from "./stores/pluginLensWarnings.store"
import { PluginRegistryStore } from "./stores/pluginRegistry.store"

export { PluginsButtonComponent } from "./components/pluginsButton/pluginsButton.component"
export { PluginViewHostComponent } from "./components/pluginViewHost/pluginViewHost.component"

/** Starts the installed plugins without holding up the app, and warns about map data no plugin reads. */
export function initializePlugins(): void {
    inject(PluginLensWarningsStore)
    void inject(PluginRegistryStore).loadInstalled()
}
