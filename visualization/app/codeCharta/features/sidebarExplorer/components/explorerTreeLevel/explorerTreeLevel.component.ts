import { NgTemplateOutlet } from "@angular/common"
import { ChangeDetectionStrategy, Component, input } from "@angular/core"
import { CodeMapNode } from "../../../../model/codeCharta.model"
import { ExplorerTreeNodeComponent } from "../explorerTreeNode/explorerTreeNode.component"

@Component({
    selector: "cc-explorer-tree-level",
    templateUrl: "./explorerTreeLevel.component.html",
    changeDetection: ChangeDetectionStrategy.OnPush,
    imports: [NgTemplateOutlet, ExplorerTreeNodeComponent]
})
export class ExplorerTreeLevelComponent {
    readonly node = input.required<CodeMapNode>()
    readonly depth = input.required<number>()
}
