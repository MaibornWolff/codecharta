import { computed, Injectable, inject, Signal } from "@angular/core"
import { Store } from "@ngrx/store"
import { CcState, PluginLensData } from "../../../model/codeCharta.model"
import { accumulatedDataSelector } from "../../../renderer/renderModel/renderModel.facade"
import { visibleFileStatesSelector } from "../../../stores/fileStore/fileStore.facade"
import { currentFocusedNodePathSelector, selectedNodePathSelector } from "../../../stores/sharedView/sharedView.read.facade"
import { PluginData } from "../model/pluginApi"
import { excludedPathsOf, pluginDataOf, ShownFiles, shownFilesOf } from "../services/pluginData"
import { PluginLensValidation, PluginLensValidator } from "../services/pluginLensValidation"

/** The shown maps as each plugin sees them: its own lens, validated once per loaded map. */
@Injectable({ providedIn: "root" })
export class PluginDataStore {
    private readonly store = inject<Store<CcState>>(Store)
    private readonly fileStates = this.store.selectSignal(visibleFileStatesSelector)
    private readonly focusedPath = this.store.selectSignal(currentFocusedNodePathSelector)
    private readonly selectedPath = this.store.selectSignal(selectedNodePathSelector)
    private readonly decoratedMap = this.store.selectSignal(accumulatedDataSelector)
    private readonly excludedPaths = computed(() => excludedPathsOf(this.decoratedMap().unifiedMapNode), { equal: haveSamePaths })

    readonly shownFiles: Signal<ShownFiles> = computed(() => shownFilesOf(this.fileStates()))

    dataFor(pluginId: string, validate: PluginLensValidator): Signal<PluginData> {
        const validateOnce = validatingOnce(validate)
        return computed(() =>
            pluginDataOf(this.shownFiles(), pluginLenses => validateOnce(pluginLenses[pluginId]).lens, {
                focusedPath: this.focusedPath() ?? null,
                selectedPath: this.selectedPath() ?? null,
                excludedPaths: this.excludedPaths()
            })
        )
    }
}

function haveSamePaths(paths: string[], otherPaths: string[]): boolean {
    return paths.length === otherPaths.length && paths.every((path, index) => path === otherPaths[index])
}

function validatingOnce(validate: PluginLensValidator): PluginLensValidator {
    const validations = new WeakMap<PluginLensData, PluginLensValidation>()
    return lens => {
        if (lens === undefined) {
            return validate(lens)
        }
        const validation = validations.get(lens) ?? validate(lens)
        validations.set(lens, validation)
        return validation
    }
}
