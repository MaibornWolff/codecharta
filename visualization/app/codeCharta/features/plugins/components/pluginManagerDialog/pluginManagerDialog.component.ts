import { ChangeDetectionStrategy, Component, ElementRef, inject, signal, viewChild } from "@angular/core"
import { desktopPluginsFolder } from "../../services/desktopPluginsFolder"
import { PluginEntry, PluginImport, PluginRegistryStore } from "../../stores/pluginRegistry.store"

@Component({
    selector: "cc-plugin-manager-dialog",
    templateUrl: "./pluginManagerDialog.component.html",
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class PluginManagerDialogComponent {
    private readonly pluginRegistryStore = inject(PluginRegistryStore)
    private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>("dialog")

    readonly plugins = this.pluginRegistryStore.plugins
    readonly folderProblems = this.pluginRegistryStore.folderProblems
    readonly pluginsFolderPath = desktopPluginsFolder()?.path ?? null
    readonly pendingImport = signal<PluginImport | null>(null)
    readonly importProblem = signal<string | null>(null)

    open() {
        this.dialog().nativeElement.showModal()
    }

    close() {
        this.cancelImport()
        this.dialog().nativeElement.close()
    }

    async readPackage(input: HTMLInputElement) {
        const file = input.files?.[0]
        input.value = ""
        if (!file) {
            return
        }
        this.importProblem.set(null)
        try {
            this.pendingImport.set(this.pluginRegistryStore.prepareImport(new Uint8Array(await file.arrayBuffer())))
        } catch (error) {
            this.importProblem.set(`${file.name}: ${error instanceof Error ? error.message : String(error)}`)
        }
    }

    async confirmImport() {
        const pendingImport = this.pendingImport()
        this.pendingImport.set(null)
        if (pendingImport) {
            await this.pluginRegistryStore.install(pendingImport.pluginPackage)
        }
    }

    cancelImport() {
        this.pendingImport.set(null)
        this.importProblem.set(null)
    }

    setEnabled(plugin: PluginEntry, isEnabled: boolean) {
        void this.pluginRegistryStore.setEnabled(plugin.manifest.id, isEnabled)
    }

    remove(plugin: PluginEntry) {
        void this.pluginRegistryStore.remove(plugin.manifest.id)
    }
}
