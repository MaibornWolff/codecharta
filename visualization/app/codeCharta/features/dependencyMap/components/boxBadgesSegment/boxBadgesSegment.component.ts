import { ChangeDetectionStrategy, Component, computed, inject } from "@angular/core"
import { toSignal } from "@angular/core/rxjs-interop"
import { DEPENDENCY_BOX_BADGES, DependencyBoxBadge } from "../../../../model/dependencyGraph.model"
import { BOX_BADGE_LEGEND, upwardLineOf } from "../../../../renderer/dependencyGraph/dependencyGraph.facade"
import {
    AxisCardComponent,
    ResetSettingsButtonComponent,
    SelectionShortcutsComponent,
    SettingsPopoverShellComponent
} from "../../../shared/facade"
import { DependencyMapReadStore } from "../../stores/dependencyMap.read.store"
import { DependencyMapWriteStore } from "../../stores/dependencyMap.write.store"
import { BoxBadgeSampleComponent } from "../boxBadgeSample/boxBadgeSample.component"
import { SAMPLE_CARD_WIDTH_CLASS, SAMPLE_ROW_CLASS } from "../dependencyBarStyle/dependencyBarCard"
import { invertedBoxBadges, nameOfShownBoxBadges, withBoxBadge } from "./shownBoxBadges"

@Component({
    selector: "cc-box-badges-segment",
    templateUrl: "./boxBadgesSegment.component.html",
    changeDetection: ChangeDetectionStrategy.OnPush,
    host: { class: "contents" },
    imports: [
        AxisCardComponent,
        BoxBadgeSampleComponent,
        ResetSettingsButtonComponent,
        SelectionShortcutsComponent,
        SettingsPopoverShellComponent
    ]
})
export class BoxBadgesSegmentComponent {
    private readonly writeStore = inject(DependencyMapWriteStore)
    private readonly readStore = inject(DependencyMapReadStore)
    private readonly settings = toSignal(this.readStore.persistedSettings$, { requireSync: true })

    readonly popoverId = "dependency-bar-box-badges-popover"
    readonly anchorName = "dependency-bar-box-badges-card"
    readonly resetKeys = ["preferences.dependencyGraph.shownBoxBadges"]
    readonly cardWidthClass = SAMPLE_CARD_WIDTH_CLASS
    readonly sampleRowClass = SAMPLE_ROW_CLASS

    private readonly shownBadges = computed(() => this.settings().shownBoxBadges)
    readonly entries = computed(() => BOX_BADGE_LEGEND.map(entry => ({ ...entry, isShown: this.shownBadges().includes(entry.mark) })))
    readonly shownEntries = computed(() => this.entries().filter(entry => entry.isShown))
    readonly chosenLabel = computed(() => nameOfShownBoxBadges(this.shownBadges(), BOX_BADGE_LEGEND))
    readonly upwardLine = computed(() => upwardLineOf(this.settings().edgeColors, this.settings().lineStyleShows))

    toggle(badge: DependencyBoxBadge, isShown: boolean): void {
        this.show(withBoxBadge(this.shownBadges(), badge, isShown))
    }

    showAll(): void {
        this.show([...DEPENDENCY_BOX_BADGES])
    }

    showNone(): void {
        this.show([])
    }

    invert(): void {
        this.show(invertedBoxBadges(this.shownBadges()))
    }

    private show(shownBoxBadges: DependencyBoxBadge[]): void {
        this.writeStore.changeSettings({ shownBoxBadges })
    }
}
