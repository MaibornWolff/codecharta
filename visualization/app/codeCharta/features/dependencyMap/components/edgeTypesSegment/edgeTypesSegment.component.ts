import { ChangeDetectionStrategy, Component, computed, inject } from "@angular/core"
import { toSignal } from "@angular/core/rxjs-interop"
import { edgeTypesCarriedBy } from "../../../../lenses/dependency/dependencyLens.facade"
import { DependencyEdgeType } from "../../../../model/dependencyGraph.model"
import { edgeLegend } from "../../../../renderer/dependencyGraph/dependencyGraph.facade"
import {
    AxisCardComponent,
    InlineColorPickerComponent,
    ResetSettingsButtonComponent,
    SelectionShortcutsComponent,
    SettingsPopoverShellComponent
} from "../../../shared/facade"
import { DependencyMapReadStore } from "../../stores/dependencyMap.read.store"
import { DependencyMapWriteStore } from "../../stores/dependencyMap.write.store"
import { SAMPLE_CARD_WIDTH_CLASS, SAMPLE_ROW_CLASS } from "../dependencyBarStyle/dependencyBarCard"
import { WIDE_BAR_POPOVER_WIDTH_CLASS } from "../dependencyBarStyle/dependencyBarPopover"
import { EdgeTypeSampleComponent } from "../edgeTypeSample/edgeTypeSample.component"
import { invertedEdgeTypes, nameOfShownEdgeTypes, withAllEdgeTypes, withoutEdgeTypes } from "./shownEdgeTypes"

@Component({
    selector: "cc-edge-types-segment",
    templateUrl: "./edgeTypesSegment.component.html",
    changeDetection: ChangeDetectionStrategy.OnPush,
    host: { class: "contents" },
    imports: [
        AxisCardComponent,
        EdgeTypeSampleComponent,
        InlineColorPickerComponent,
        ResetSettingsButtonComponent,
        SettingsPopoverShellComponent,
        SelectionShortcutsComponent
    ]
})
export class EdgeTypesSegmentComponent {
    private readonly readStore = inject(DependencyMapReadStore)
    private readonly writeStore = inject(DependencyMapWriteStore)
    private readonly edgeMetric = toSignal(this.readStore.sharedEdgeMetric$, { requireSync: true })
    private readonly settings = toSignal(this.readStore.persistedSettings$, { requireSync: true })

    readonly popoverId = "dependency-bar-edges-popover"
    readonly anchorName = "dependency-bar-edges-card"
    readonly popoverWidthClass = WIDE_BAR_POPOVER_WIDTH_CLASS
    readonly cardWidthClass = SAMPLE_CARD_WIDTH_CLASS
    readonly sampleRowClass = SAMPLE_ROW_CLASS
    readonly shownTypesResetKeys = [
        "preferences.dependencyGraph.shownEdgeTypes",
        "preferences.dependencyGraph.isHoverLimitedToShownEdgeTypes",
        "preferences.dependencyGraph.isHoverHighlighted"
    ]
    readonly colorResetKeys = ["preferences.dependencyGraph.edgeColors"]

    private readonly carriedTypes = computed(() => edgeTypesCarriedBy(this.edgeMetric()))
    private readonly shownTypes = computed(() => this.settings().shownEdgeTypes)

    readonly entries = computed(() =>
        edgeLegend(this.settings().edgeColors, this.settings().lineStyleShows).map(entry => {
            const isCarried = this.carriedTypes().includes(entry.type)
            return { ...entry, isCarried, isShown: isCarried && this.shownTypes().includes(entry.type) }
        })
    )
    readonly shownEntries = computed(() => this.entries().filter(entry => entry.isShown))
    readonly showsEveryColor = computed(() => this.settings().lineStyleShows === "usage")
    readonly isHoverLimited = computed(() => this.settings().isHoverLimitedToShownEdgeTypes)
    readonly isHoverHighlighted = computed(() => this.settings().isHoverHighlighted)
    readonly chosenLabel = computed(() => nameOfShownEdgeTypes(this.shownTypes(), this.carriedTypes()))

    toggle(type: DependencyEdgeType, isShown: boolean): void {
        this.show(isShown ? withAllEdgeTypes(this.shownTypes(), [type]) : withoutEdgeTypes(this.shownTypes(), [type]))
    }

    showAll(): void {
        this.show(withAllEdgeTypes(this.shownTypes(), this.carriedTypes()))
    }

    showNone(): void {
        this.show(withoutEdgeTypes(this.shownTypes(), this.carriedTypes()))
    }

    invert(): void {
        this.show(invertedEdgeTypes(this.shownTypes(), this.carriedTypes()))
    }

    limitHover(isHoverLimitedToShownEdgeTypes: boolean): void {
        this.writeStore.changeSettings({ isHoverLimitedToShownEdgeTypes })
    }

    highlightHover(isHoverHighlighted: boolean): void {
        this.writeStore.changeSettings({ isHoverHighlighted })
    }

    recolor(type: DependencyEdgeType, color: string): void {
        this.writeStore.changeSettings({ edgeColors: { ...this.settings().edgeColors, [type]: color } })
    }

    private show(shownEdgeTypes: DependencyEdgeType[]): void {
        this.writeStore.changeSettings({ shownEdgeTypes })
    }
}
