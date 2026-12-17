import { ChangeDetectionStrategy, Component, viewChild } from "@angular/core"
import { PluginManagerDialogComponent } from "../pluginManagerDialog/pluginManagerDialog.component"

@Component({
    selector: "cc-plugins-button",
    templateUrl: "./pluginsButton.component.html",
    imports: [PluginManagerDialogComponent],
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class PluginsButtonComponent {
    private readonly dialog = viewChild.required(PluginManagerDialogComponent)

    showPlugins() {
        this.dialog().open()
    }
}
