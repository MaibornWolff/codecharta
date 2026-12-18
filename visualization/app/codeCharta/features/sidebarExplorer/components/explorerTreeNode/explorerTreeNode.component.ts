import { ChangeDetectionStrategy, Component, computed, effect, inject, input } from "@angular/core"
import { CodeMapNode } from "../../../../model/codeCharta.model"
import { isLeaf } from "../../../../util/codeMapHelper"
import { EXPLORER_ROW } from "../../explorerRow"
import { explorerRowId } from "../../explorerRowId"
import { EXPLORER_SELECTION } from "../../explorerSelection"
import { EXPLORER_STORAGE_SCOPE } from "../../explorerStorageScope"
import { scrollRowIntoViewWhenRendered } from "../../scrollRowIntoView"
import { ExplorerOpenFoldersService } from "../../services/explorerOpenFolders.service"
import { ExplorerRevealService } from "../../services/explorerReveal.service"
import { ExplorerRowContextMenuService } from "../../services/explorerRowContextMenu.service"
import { ExplorerRowComponent } from "../explorerRow/explorerRow.component"
import { ExplorerTreeItemIconComponent } from "../explorerTreeItemIcon/explorerTreeItemIcon.component"
import { ExplorerTreeItemNameComponent } from "../explorerTreeItemName/explorerTreeItemName.component"

@Component({
    selector: "cc-explorer-tree-node",
    templateUrl: "./explorerTreeNode.component.html",
    changeDetection: ChangeDetectionStrategy.OnPush,
    imports: [ExplorerRowComponent, ExplorerTreeItemIconComponent, ExplorerTreeItemNameComponent]
})
export class ExplorerTreeNodeComponent {
    private readonly row = inject(EXPLORER_ROW)
    private readonly selection = inject(EXPLORER_SELECTION)
    private readonly contextMenu = inject(ExplorerRowContextMenuService)
    private readonly revealService = inject(ExplorerRevealService)
    private readonly openFolders = inject(ExplorerOpenFoldersService)
    private readonly storageScope = inject(EXPLORER_STORAGE_SCOPE)

    readonly node = input.required<CodeMapNode>()
    readonly depth = input.required<number>()

    readonly isOpen = computed(() => this.openFolders.isOpen(this.node().path, this.depth() === 0))

    readonly rowId = computed(() => explorerRowId(this.storageScope, this.node().path))
    readonly rowProjection = computed(() => this.row.project(this.node()))
    readonly isSelectable = computed(() => this.rowProjection().isSelectable)
    readonly isHovered = computed(() => this.selection.isHovered(this.node()))
    readonly isSelected = computed(() => this.selection.isSelected(this.node()))
    readonly isMarked = computed(() => this.contextMenu.isMarked(this.node().path))
    readonly isRevealed = computed(() => this.revealService.revealedNodePath() === this.node().path)
    readonly isLeafNode = computed(() => isLeaf(this.node()))
    readonly children = computed(() => this.node().children ?? [])
    readonly showsChildren = computed(() => this.isOpen() && !this.rowProjection().isHidden)

    private readonly revealEffect = effect(() => this.openForRevealedDescendantAndScrollToRevealedSelf())

    private openForRevealedDescendantAndScrollToRevealedSelf() {
        const revealedNodePath = this.revealService.revealedNodePath()
        if (!revealedNodePath) {
            return
        }
        const path = this.node().path
        if (revealedNodePath.startsWith(`${path}/`)) {
            this.openFolders.setOpen(path, true)
        }
        if (revealedNodePath === path) {
            scrollRowIntoViewWhenRendered(this.rowId(), () => this.revealService.revealedNodePath() === path)
        }
    }

    onMouseEnter($event: MouseEvent) {
        const rowRect = ($event.currentTarget as HTMLElement).getBoundingClientRect()
        this.selection.hover(this.node(), rowRect)
    }

    onMouseLeave() {
        this.selection.hoverEnd()
    }

    onClick() {
        if (!this.isSelectable()) {
            return
        }
        const willBeOpen = !this.isOpen()
        this.openFolders.setOpen(this.node().path, willBeOpen)
        if (this.isLeafNode() || willBeOpen) {
            this.selection.select(this.node())
            return
        }
        const collapsingClearsSelection = this.selection.clearsSelectionOnCollapse ?? true
        if (collapsingClearsSelection) {
            this.selection.deselect()
        }
    }

    openNodeContextMenu = ($event: MouseEvent) => {
        this.contextMenu.openFor(this.node().path, $event)
    }
}
