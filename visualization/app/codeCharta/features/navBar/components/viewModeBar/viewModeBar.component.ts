import { ChangeDetectionStrategy, Component, computed, inject, input } from "@angular/core"
import { RouterLink, RouterLinkActive } from "@angular/router"
import { linkOfView, ViewId } from "../../../../routing/routePaths"
import { ViewRegistryStore } from "../../../../routing/viewRegistry.store"
import { injectIsRadialLayout } from "../../../shared/facade"
import { ModeToggleComponent } from "../modeToggle/modeToggle.component"
import { Print3DButtonComponent } from "../print3DButton/print3DButton.component"

@Component({
    selector: "cc-view-mode-bar",
    templateUrl: "./viewModeBar.component.html",
    imports: [ModeToggleComponent, Print3DButtonComponent, RouterLink, RouterLinkActive],
    changeDetection: ChangeDetectionStrategy.OnPush,
    host: { class: "block" }
})
export class ViewModeBarComponent {
    readonly view = input.required<ViewId>()

    private readonly viewRegistryStore = inject(ViewRegistryStore)

    readonly viewLink = computed(() => linkOfView(this.view()))
    readonly groupLabel = computed(() => this.viewRegistryStore.descriptorOf(this.view())?.modeGroupLabel ?? "")

    readonly isRadialLayout = injectIsRadialLayout()
}
