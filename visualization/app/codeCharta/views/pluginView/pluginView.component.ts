import { ChangeDetectionStrategy, Component } from "@angular/core"
import { PluginViewHostComponent } from "../../features/plugins/facade"

@Component({
    selector: "cc-plugin-view",
    template: "<cc-plugin-view-host />",
    imports: [PluginViewHostComponent],
    changeDetection: ChangeDetectionStrategy.OnPush
})
export class PluginViewComponent {}
