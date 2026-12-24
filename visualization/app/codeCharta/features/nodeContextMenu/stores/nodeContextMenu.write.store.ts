import { Injectable, inject } from "@angular/core"
import { Router } from "@angular/router"
import { Store } from "@ngrx/store"
import { hierarchy } from "d3-hierarchy"
import { CcState, CodeMapNode } from "../../../model/codeCharta.model"
import { routeLinks, ViewId } from "../../../routing/routePaths"
import { ViewHandoffStore } from "../../../routing/viewHandoff.store"
import {
    addExcludedNodesIfNotResultsInEmptyMap,
    addFlattenedNodes,
    focusNode,
    keepHighlight,
    markPackages,
    removeFlattenedNodes,
    removeKeptHighlight,
    setRightClickedNodeData,
    unfocusNode,
    unmarkPackage
} from "../../../stores/sharedView/sharedView.write.facade"
import { dispatchRuleChange } from "../../../util/dispatchAfterPaint"
import { ruleForNodePath, storedRulesForNodePath } from "../../../util/nodeRules/gitignorePattern"

type RuleableNode = Pick<CodeMapNode, "path" | "type">

const ruleItemsFor = (node: RuleableNode) => [{ path: ruleForNodePath(node.path), nodeType: node.type }]

const storedRuleItemsFor = (node: RuleableNode) => storedRulesForNodePath(node.path).map(path => ({ path, nodeType: node.type }))

@Injectable({
    providedIn: "root"
})
export class NodeContextMenuWriteStore {
    private readonly router = inject(Router)
    private readonly viewHandoffStore = inject(ViewHandoffStore)

    constructor(private readonly store: Store<CcState>) {}

    showNodeInView(view: ViewId, nodePath: string) {
        this.viewHandoffStore.handOverNode(view, nodePath)
        void this.router.navigateByUrl(routeLinks[view])
    }

    focus(path: string) {
        this.store.dispatch(focusNode({ value: path }))
    }

    unfocus() {
        this.store.dispatch(unfocusNode())
    }

    flattenNode(node: RuleableNode) {
        dispatchRuleChange(this.store, "flatten", addFlattenedNodes({ items: ruleItemsFor(node) }))
    }

    unflattenNode(node: RuleableNode) {
        dispatchRuleChange(this.store, "flatten", removeFlattenedNodes({ items: storedRuleItemsFor(node) }))
    }

    excludeNode(node: RuleableNode) {
        dispatchRuleChange(this.store, "exclude", addExcludedNodesIfNotResultsInEmptyMap({ items: ruleItemsFor(node) }))
    }

    keepHighlight(node: CodeMapNode) {
        this.store.dispatch(keepHighlight({ paths: pathsOfNodeAndDescendants(node) }))
    }

    removeHighlight(node: CodeMapNode) {
        this.store.dispatch(removeKeptHighlight({ paths: pathsOfNodeAndDescendants(node) }))
    }

    markFolder(path: string, color: string) {
        this.store.dispatch(markPackages({ packages: [{ path, color }] }))
    }

    unmarkFolder(path: string) {
        this.store.dispatch(unmarkPackage({ path }))
    }

    openMenuForExplorerRow(nodePath: string, xPosition: number, yPosition: number) {
        this.store.dispatch(
            setRightClickedNodeData({
                value: {
                    nodeId: nodePath,
                    xPositionOfRightClickEvent: xPosition,
                    yPositionOfRightClickEvent: yPosition,
                    origin: "explorer"
                }
            })
        )
    }

    closeMenu() {
        this.store.dispatch(setRightClickedNodeData({ value: null }))
    }
}

function pathsOfNodeAndDescendants(node: CodeMapNode): string[] {
    return hierarchy(node)
        .descendants()
        .map(({ data }) => data.path)
}
