import { signal } from "@angular/core"
import { TestBed } from "@angular/core/testing"
import { provideRouter, Router } from "@angular/router"
import { MockStore, provideMockStore } from "@ngrx/store/testing"
import { fireEvent, render, screen, within } from "@testing-library/angular"
import { of } from "rxjs"
import { pathsWithDependencyLevelsSelector } from "../../../../lenses/dependency/dependencyLens.facade"
import { hasDomainDataSelector, pathsWithDomainWordsSelector } from "../../../../lenses/domain/domainLens.facade"
import { provideMockState } from "../../../../mocks/state.mocks"
import { CodeMapNode, NodeType } from "../../../../model/codeCharta.model"
import { flattenPredicateSelector } from "../../../../renderer/renderModel/renderModel.facade"
import { rightClickedCodeMapNodeSelector } from "../../../../renderer/renderModel/rightClickedCodeMapNode.selector"
import { ActiveViewStore } from "../../../../routing/activeView.store"
import { routeLinks, ViewId } from "../../../../routing/routePaths"
import { ViewDescriptor } from "../../../../routing/viewDescriptor"
import { ViewHandoffStore } from "../../../../routing/viewHandoff.store"
import { ViewRegistryStore } from "../../../../routing/viewRegistry.store"
import { isDeltaStateSelector } from "../../../../stores/fileStore/fileStore.facade"
import { isRadialLayoutSelector } from "../../../../stores/mapState/mapState.read.facade"
import { currentFocusedNodePathSelector, keptHighlightPathsSelector } from "../../../../stores/sharedView/sharedView.read.facade"
import {
    addExcludedNodesIfNotResultsInEmptyMap,
    addFlattenedNodes,
    focusNode,
    keepHighlight,
    removeKeptHighlight,
    setRightClickedNodeData,
    unfocusNode
} from "../../../../stores/sharedView/sharedView.write.facade"
import { rightClickedNodeDataSelector } from "../../../../stores/sharedView/store/rightClickedNodeData/rightClickedNodeData.selector"
import { LocalSourceService } from "../../../localSource/facade"
import { DependencyGraphScreenshotService } from "../../../screenshot/facade"
import { ExplorerRevealService } from "../../../sidebarExplorer/facade"
import {
    DEFAULT_NODE_CONTEXT_MENU_CAPABILITIES,
    NODE_CONTEXT_MENU_CAPABILITIES,
    NodeContextMenuCapabilities
} from "../../nodeContextMenuCapabilities"
import { currentMarkColorSelector, markFolderItemsSelector } from "../../selectors/markFolderItems.selector"
import { NodeContextMenuComponent } from "./nodeContextMenu.component"

describe("nodeContextMenu component", () => {
    const fileNode = {
        id: 1,
        name: "RatingBean.java",
        path: "/root/src/RatingBean.java",
        type: NodeType.FILE,
        attributes: {}
    } as CodeMapNode

    const folderNode = {
        id: 2,
        name: "src",
        path: "/root/src",
        type: NodeType.FOLDER,
        attributes: {},
        children: [fileNode]
    } as CodeMapNode

    const FOLDER_FOCUS_CAPABILITIES: NodeContextMenuCapabilities = { focusableNodes: "folders", showMapActions: false, showExclude: true }

    const rootNode = {
        id: 0,
        name: "root",
        path: "/root",
        type: NodeType.FOLDER,
        attributes: {},
        children: [folderNode]
    } as CodeMapNode

    const explorerRevealServiceMock = { revealNode: jest.fn() }
    const dependencyGraphScreenshotMock = { canScreenshotBox: jest.fn(() => false), screenshotBox: jest.fn() }
    const localSourceMock = {
        isAvailable: signal(false),
        findSource: jest.fn().mockResolvedValue({ status: "cancelled" }),
        chooseFolder: jest.fn().mockResolvedValue({ status: "cancelled" }),
        editorTargetOf: jest.fn().mockResolvedValue(null),
        isMapRoot: (path: string) => path === "/root"
    }

    beforeEach(() => {
        jest.clearAllMocks()
    })

    type RenderMenuOptions = {
        node?: CodeMapNode | null
        origin?: "codeMap" | "explorer" | "radialMap" | "dependencyMap"
        activeView?: ViewId
        focusedNodePath?: string
        capabilities?: NodeContextMenuCapabilities
        pathsWithDomainWords?: ReadonlySet<string>
        isDeltaState?: boolean
        pathsWithDependencyLevels?: ReadonlySet<string>
        isFlattened?: (node: CodeMapNode) => boolean
        isRadialLayout?: boolean
        keptHighlightPaths?: string[]
        isLocalSourceSupported?: boolean
    }

    async function renderMenu({
        node = fileNode,
        origin = "codeMap",
        focusedNodePath,
        capabilities = DEFAULT_NODE_CONTEXT_MENU_CAPABILITIES,
        pathsWithDomainWords = new Set([folderNode.path, fileNode.path]),
        isDeltaState = false,
        pathsWithDependencyLevels = new Set<string>(),
        isFlattened = () => false,
        isRadialLayout = false,
        keptHighlightPaths = [],
        activeView = "metrics",
        isLocalSourceSupported = false
    }: RenderMenuOptions = {}) {
        localSourceMock.isAvailable.set(isLocalSourceSupported)
        const rightClickedNodeData = node
            ? { nodeId: node.id, xPositionOfRightClickEvent: 10, yPositionOfRightClickEvent: 20, origin }
            : null
        const renderResult = await render(NodeContextMenuComponent, {
            providers: [
                provideRouter([]),
                provideMockState(),
                provideMockStore({
                    selectors: [
                        { selector: flattenPredicateSelector, value: isFlattened },
                        { selector: rightClickedNodeDataSelector, value: rightClickedNodeData },
                        { selector: rightClickedCodeMapNodeSelector, value: node },
                        { selector: currentFocusedNodePathSelector, value: focusedNodePath },
                        { selector: markFolderItemsSelector, value: [{ color: "red", isMarked: false }] },
                        { selector: currentMarkColorSelector, value: null },
                        { selector: hasDomainDataSelector, value: pathsWithDomainWords.size > 0 },
                        { selector: pathsWithDomainWordsSelector, value: pathsWithDomainWords },
                        { selector: isDeltaStateSelector, value: isDeltaState },
                        { selector: pathsWithDependencyLevelsSelector, value: pathsWithDependencyLevels },
                        { selector: isRadialLayoutSelector, value: isRadialLayout },
                        { selector: keptHighlightPathsSelector, value: keptHighlightPaths }
                    ]
                }),
                { provide: ExplorerRevealService, useValue: explorerRevealServiceMock },
                { provide: LocalSourceService, useValue: localSourceMock },
                { provide: DependencyGraphScreenshotService, useValue: dependencyGraphScreenshotMock },
                { provide: ActiveViewStore, useValue: { activeView$: of(activeView) } },
                { provide: NODE_CONTEXT_MENU_CAPABILITIES, useValue: capabilities }
            ]
        })
        const store = TestBed.inject(MockStore)
        const dispatchSpy = jest.spyOn(store, "dispatch")
        return { ...renderResult, store, dispatchSpy }
    }

    it("should not show the menu when no node was right-clicked", async () => {
        // Arrange & Act
        const { container } = await renderMenu({ node: null })

        // Assert
        expect(container.querySelector("#codemap-context-menu")).toBe(null)
    })

    it("should show all file actions without a color row when right-clicking a file on the map", async () => {
        // Arrange & Act
        const { container } = await renderMenu()

        // Assert
        expect(screen.getByText("…/RatingBean.java")).not.toBe(null)
        expect(screen.getByText("Show in Explorer")).not.toBe(null)
        expect(screen.queryByText("Focus")).toBe(null)
        expect(screen.getByText("Keep Highlight")).not.toBe(null)
        expect(screen.getByText("Flatten & decolor")).not.toBe(null)
        expect(screen.getByText("Exclude")).not.toBe(null)
        expect(container.querySelector(".colorButton")).toBe(null)
    })

    it.each([
        "radialMap",
        "explorer"
    ] as const)("should offer the highlight and folder marking in the sunburst for a right-click from the %s", async origin => {
        // Arrange & Act
        await renderMenu({ node: folderNode, origin, isRadialLayout: true })

        // Assert
        expect(screen.getByText("Focus")).not.toBe(null)
        expect(screen.getByText("Keep Highlight")).not.toBe(null)
        expect(screen.getByText("Flatten & decolor")).not.toBe(null)
        expect(screen.getByText("Exclude")).not.toBe(null)
        expect(document.querySelector("cc-mark-folder-row")).not.toBe(null)
    })

    it("should not offer to focus a file in the sunburst", async () => {
        // Arrange & Act
        await renderMenu({ node: fileNode, origin: "radialMap", isRadialLayout: true })

        // Assert
        expect(screen.queryByText("Focus")).toBe(null)
        expect(screen.getByText("Exclude")).not.toBe(null)
    })

    it("should set the highlight apart from the path and from Flatten for a file in the sunburst", async () => {
        // Arrange & Act
        const { container } = await renderMenu({ node: fileNode, origin: "radialMap", isRadialLayout: true })

        // Assert
        expect(container.querySelectorAll(".border-t")).toHaveLength(2)
    })

    it("should set the view actions, Flatten and the folder marking apart for a folder in the sunburst", async () => {
        // Arrange & Act
        const { container } = await renderMenu({ node: folderNode, origin: "radialMap", isRadialLayout: true })

        // Assert
        expect(container.querySelectorAll(".border-t")).toHaveLength(3)
    })

    it("should offer Show in Explorer for a right-click in the sunburst", async () => {
        // Arrange & Act
        await renderMenu({ origin: "radialMap", isRadialLayout: true })

        // Assert
        expect(screen.getByText("Show in Explorer")).not.toBe(null)
    })

    it("should hide the show-in-explorer entry when the right-click came from the explorer", async () => {
        // Arrange & Act
        await renderMenu({ origin: "explorer" })

        // Assert
        expect(screen.queryByText("Show in Explorer")).toBe(null)
    })

    it("should offer nothing but the path where the view has no map to shape", async () => {
        // Arrange & Act
        const { container } = await renderMenu({
            node: folderNode,
            origin: "explorer",
            capabilities: { focusableNodes: "none", showMapActions: false, showExclude: false },
            pathsWithDomainWords: new Set()
        })

        // Assert
        expect(screen.getByText("…/src")).not.toBe(null)
        expect(screen.queryByText("Focus")).toBe(null)
        expect(screen.queryByText("Keep Highlight")).toBe(null)
        expect(screen.queryByText("Flatten & decolor")).toBe(null)
        expect(screen.queryByText("Exclude")).toBe(null)
        expect(screen.queryByText("Show in Domain")).toBe(null)
        expect(container.querySelector(".colorButton")).toBe(null)
    })

    it("should hand the node over to the jump target view and close", async () => {
        // Arrange
        await renderMenu({ capabilities: { focusableNodes: "none", showMapActions: false, showExclude: false }, activeView: "domain" })
        const viewHandoffStore = TestBed.inject(ViewHandoffStore)
        const navigateByUrl = jest.spyOn(TestBed.inject(Router), "navigateByUrl").mockResolvedValue(true)

        // Act
        fireEvent.click(screen.getByText("Show in Metrics"))

        // Assert
        expect(viewHandoffStore.takeNodeFor("metrics")).toBe("/root/src/RatingBean.java")
        expect(navigateByUrl).toHaveBeenCalledWith(routeLinks.metrics)
    })

    it("should hide the jump to the domain view for a file without domain words", async () => {
        // Arrange & Act
        await renderMenu({ node: fileNode, pathsWithDomainWords: new Set([folderNode.path]) })

        // Assert
        expect(screen.queryByText("Show in Domain")).toBe(null)
    })

    it("should hide the jump to the domain view for a folder without domain words", async () => {
        // Arrange & Act
        await renderMenu({ node: folderNode, pathsWithDomainWords: new Set(["/root"]) })

        // Assert
        expect(screen.queryByText("Show in Domain")).toBe(null)
    })

    it.each([
        ["file", fileNode],
        ["folder", folderNode]
    ])("should offer the jump to the domain view for a %s carrying domain words", async (_nodeKind, node) => {
        // Arrange & Act
        await renderMenu({ node, pathsWithDomainWords: new Set([node.path]) })

        // Assert
        expect(screen.getByText("Show in Domain")).not.toBe(null)
    })

    it("should hide the jump to the dependency view for a node the dependency graph cannot show", async () => {
        // Arrange & Act
        await renderMenu({ pathsWithDependencyLevels: new Set(["/root/src"]) })

        // Assert
        expect(screen.queryByText("Show in Dependencies")).toBe(null)
    })

    it("should hide the jump to the dependency view in compare mode, which the dependency view cannot show", async () => {
        // Arrange & Act
        await renderMenu({ isDeltaState: true, pathsWithDependencyLevels: new Set(["/root/src/RatingBean.java"]) })

        // Assert
        expect(screen.queryByText("Show in Dependencies")).toBe(null)
        expect(screen.getByText("Show in Domain")).not.toBe(null)
    })

    it("should offer the jump to the dependency view for a node in the dependency graph, next to the domain view", async () => {
        // Arrange
        await renderMenu({ pathsWithDependencyLevels: new Set(["/root/src", "/root/src/RatingBean.java"]) })
        const navigateByUrl = jest.spyOn(TestBed.inject(Router), "navigateByUrl").mockResolvedValue(true)
        const offeredJumps = screen.getAllByText(/^\s*Show in (Domain|Dependencies)\s*$/).map(item => item.textContent.trim())

        // Act
        fireEvent.click(screen.getByText("Show in Dependencies"))

        // Assert
        expect(offeredJumps).toEqual(["Show in Domain", "Show in Dependencies"])
        expect(TestBed.inject(ViewHandoffStore).takeNodeFor("dependencies")).toBe("/root/src/RatingBean.java")
        expect(navigateByUrl).toHaveBeenCalledWith(routeLinks.dependencies)
    })

    it("should offer the jump to a plugin view only while it is available and asks for one", async () => {
        // Arrange
        const { detectChanges } = await renderMenu()
        const pluginView = (viewId: string, isAvailable: boolean, label?: string): ViewDescriptor => ({
            id: `plugin/report/${viewId}`,
            tabLabel: viewId,
            tabTitle: viewId,
            modeGroupLabel: viewId,
            jumpTarget: label && { label, icon: "fa-solid fa-file", hoverHint: label },
            isAvailable: signal(isAvailable)
        })
        TestBed.inject(ViewRegistryStore).register([
            pluginView("overview", true, "Show in Report"),
            pluginView("hidden", false, "Show in Hidden"),
            pluginView("plain", true)
        ])
        detectChanges()
        const navigateByUrl = jest.spyOn(TestBed.inject(Router), "navigateByUrl").mockResolvedValue(true)
        const offeredJumps = screen.getAllByText(/^\s*Show in (Domain|Report|Hidden|plain)\s*$/).map(item => item.textContent.trim())

        // Act
        fireEvent.click(screen.getByText("Show in Report"))

        // Assert
        expect(offeredJumps).toEqual(["Show in Domain", "Show in Report"])
        expect(TestBed.inject(ViewHandoffStore).takeNodeFor("plugin/report/overview")).toBe("/root/src/RatingBean.java")
        expect(navigateByUrl).toHaveBeenCalledWith("/plugin/report/overview")
    })

    it("should offer the jumps to every other view, whichever view the menu is in", async () => {
        // Arrange & Act
        await renderMenu({ activeView: "dependencies", pathsWithDependencyLevels: new Set(["/root/src/RatingBean.java"]) })

        // Assert
        const offeredJumps = screen.getAllByText(/^\s*Show in (Metrics|Domain|Dependencies)\s*$/).map(item => item.textContent.trim())
        expect(offeredJumps).toEqual(["Show in Metrics", "Show in Domain"])
    })

    it("should offer Exclude alone, below a divider, where the view has no map to shape", async () => {
        // Arrange
        const { container, dispatchSpy } = await renderMenu({
            node: folderNode,
            capabilities: { focusableNodes: "none", showMapActions: false, showExclude: true }
        })

        // Act
        fireEvent.click(screen.getByText("Exclude"))

        // Assert
        expect(screen.queryByText("Flatten & decolor")).toBe(null)
        expect(container.querySelector(".colorButton")).toBe(null)
        expect(screen.getByText("Exclude").closest("cc-context-menu-item").previousElementSibling.classList).toContain("border-t")
        expect(dispatchSpy).toHaveBeenCalledWith(
            addExcludedNodesIfNotResultsInEmptyMap({ items: [{ path: folderNode.path, nodeType: NodeType.FOLDER }] })
        )
    })

    it("should offer Focus above Exclude for a folder where the view focuses folders only", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu({ node: folderNode, origin: "dependencyMap", capabilities: FOLDER_FOCUS_CAPABILITIES })

        // Act
        fireEvent.click(screen.getByText("Focus"))

        // Assert
        expect(screen.queryByText("Keep Highlight")).toBe(null)
        expect(dispatchSpy).toHaveBeenCalledWith(focusNode({ value: folderNode.path }))
    })

    it("should not offer Focus for a file where the view focuses folders only, and keep a single divider above Exclude", async () => {
        // Arrange & Act
        const { container } = await renderMenu({ origin: "dependencyMap", capabilities: FOLDER_FOCUS_CAPABILITIES })

        // Assert
        expect(screen.queryByText("Focus")).toBe(null)
        expect(container.querySelectorAll(".border-t").length).toBe(1)
    })

    it("should offer to leave the focus of a parent folder where the view focuses folders only", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu({
            origin: "dependencyMap",
            capabilities: FOLDER_FOCUS_CAPABILITIES,
            focusedNodePath: folderNode.path
        })

        // Act
        fireEvent.click(screen.getByText("Unfocus Parent"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(unfocusNode())
    })

    it("should show the color row for folders", async () => {
        // Arrange & Act
        const { container } = await renderMenu({ node: folderNode })

        // Assert
        expect(container.querySelectorAll(".colorButton").length).toBe(1)
    })

    it("should copy the node path without the root segment when clicking the header", async () => {
        // Arrange
        const writeText = jest.fn().mockResolvedValue(undefined)
        Object.assign(navigator, { clipboard: { writeText } })
        await renderMenu()

        // Act
        fireEvent.click(screen.getByTitle("Copy path to clipboard"))

        // Assert
        expect(writeText).toHaveBeenCalledWith("src/RatingBean.java")
    })

    it("should reveal the node in the explorer and close the menu when clicking show in explorer", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu()

        // Act
        fireEvent.click(screen.getByText("Show in Explorer"))

        // Assert
        expect(explorerRevealServiceMock.revealNode).toHaveBeenCalledWith("/root/src/RatingBean.java")
        expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
    })

    it("should focus the folder and close the menu when clicking focus", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu({ node: folderNode })

        // Act
        fireEvent.click(screen.getByText("Focus"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(focusNode({ value: folderNode.path }))
        expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
    })

    it("should show unfocus instead of focus when the node is focused", async () => {
        // Arrange & Act
        await renderMenu({ focusedNodePath: fileNode.path })

        // Assert
        expect(screen.queryByText("Focus")).toBe(null)
        expect(screen.getByText("Unfocus")).not.toBe(null)
    })

    it("should offer a single way out of the focus, since a focus replaces the one before it", async () => {
        // Arrange & Act
        await renderMenu({ focusedNodePath: fileNode.path })

        // Assert
        expect(screen.queryByText("Unfocus All")).toBe(null)
    })

    it("should close when pointing down outside the menu", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu()

        // Act
        fireEvent.pointerDown(document.body)

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
    })

    it("should stay open when pointing down inside the menu", async () => {
        // Arrange
        const { container, dispatchSpy } = await renderMenu()

        // Act
        fireEvent.pointerDown(container.querySelector("#codemap-context-menu"))

        // Assert
        expect(dispatchSpy).not.toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
    })

    it("should close on wheel outside the menu", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu()

        // Act
        fireEvent.wheel(document.body)

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
    })

    it("should close on window resize", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu()

        // Act
        fireEvent(window, new Event("resize"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
    })

    it("should flatten the node when clicking flatten", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu()

        // Act
        fireEvent.click(screen.getByText("Flatten & decolor"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(
            addFlattenedNodes({ items: [{ path: "/root/src/RatingBean.java", nodeType: NodeType.FILE }] })
        )
    })

    it("should flatten exactly the node whose name holds glob characters", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu({ node: { ...fileNode, name: "[id].tsx", path: "/root/src/[id].tsx" } })

        // Act
        fireEvent.click(screen.getByText("Flatten & decolor"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(
            addFlattenedNodes({ items: [{ path: String.raw`/root/src/\[id\].tsx`, nodeType: NodeType.FILE }] })
        )
    })

    it("should offer to show a flattened node again", async () => {
        // Arrange & Act — flatness is answered by the map, not by a flag on the node
        await renderMenu({ node: { ...fileNode }, isFlattened: () => true })

        // Assert
        expect(screen.queryByText("Flatten & decolor")).toBe(null)
        expect(screen.getByText("Show")).not.toBe(null)
    })

    it("should exclude the node when clicking exclude", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu()

        // Act
        fireEvent.click(screen.getByText("Exclude"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(
            addExcludedNodesIfNotResultsInEmptyMap({
                items: [{ path: "/root/src/RatingBean.java", nodeType: NodeType.FILE }]
            })
        )
    })

    it("should offer to remove the highlight when the node is constantly highlighted", async () => {
        // Arrange & Act
        await renderMenu({ keptHighlightPaths: [fileNode.path] })

        // Assert
        expect(screen.queryByText("Keep Highlight")).toBe(null)
        expect(screen.getByText("Remove Highlight")).not.toBe(null)
    })

    it("should keep the highlight on a folder and everything inside it", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu({ node: folderNode })

        // Act
        fireEvent.click(screen.getByText("Keep Highlight"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(keepHighlight({ paths: [folderNode.path, fileNode.path] }))
    })

    it("should remove the kept highlight from a folder and everything inside it", async () => {
        // Arrange
        const { dispatchSpy } = await renderMenu({ node: folderNode, keptHighlightPaths: [folderNode.path, fileNode.path] })

        // Act
        fireEvent.click(screen.getByText("Remove Highlight"))

        // Assert
        expect(dispatchSpy).toHaveBeenCalledWith(removeKeptHighlight({ paths: [folderNode.path, fileNode.path] }))
    })

    describe("local source", () => {
        const menu = () => within(document.querySelector<HTMLElement>("#codemap-context-menu"))

        it("should not offer the local source where the browser cannot open a folder", async () => {
            // Arrange & Act
            await renderMenu({ isLocalSourceSupported: false })

            // Assert
            expect(menu().queryByText("Show Source")).toBe(null)
            expect(menu().queryByText("Open in VS Code")).toBe(null)
        })

        it("should offer to show a file's source and open it in VS Code", async () => {
            // Arrange & Act
            await renderMenu({ isLocalSourceSupported: true })

            // Assert
            expect(menu().getByText("Show Source")).not.toBe(null)
            expect(menu().getByText("Open in VS Code")).not.toBe(null)
            expect(menu().queryByText("Set Local Folder…")).toBe(null)
        })

        it("should offer to set the local folder on the map's root only", async () => {
            // Arrange & Act
            await renderMenu({ node: rootNode, isLocalSourceSupported: true })

            // Assert
            expect(menu().getByText("Set Local Folder…")).not.toBe(null)
            expect(menu().queryByText("Show Source")).toBe(null)
        })

        it.each([
            ["Show Source", () => localSourceMock.findSource],
            ["Open in VS Code", () => localSourceMock.editorTargetOf]
        ])("should close the menu and look up the file for %s", async (item, lookup) => {
            // Arrange
            const { dispatchSpy } = await renderMenu({ isLocalSourceSupported: true })

            // Act
            fireEvent.click(menu().getByText(item))

            // Assert
            expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
            expect(lookup()).toHaveBeenCalledWith(fileNode.path)
        })

        it("should close the menu and look up the map on Set VS Code Folder", async () => {
            // Arrange
            const { dispatchSpy } = await renderMenu({ node: rootNode, isLocalSourceSupported: true })

            // Act
            fireEvent.click(menu().getByText("Set VS Code Folder…"))

            // Assert
            expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
            expect(localSourceMock.editorTargetOf).toHaveBeenCalledWith(rootNode.path)
        })

        it("should close the menu and ask for the folder on Set Local Folder", async () => {
            // Arrange
            const { dispatchSpy } = await renderMenu({ node: rootNode, isLocalSourceSupported: true })

            // Act
            fireEvent.click(menu().getByText("Set Local Folder…"))

            // Assert
            expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
            expect(localSourceMock.chooseFolder).toHaveBeenCalledWith(rootNode.path)
        })
    })

    describe("folder screenshot", () => {
        const menu = () => within(document.querySelector<HTMLElement>("#codemap-context-menu"))

        it("should offer a screenshot of a folder whose box the dependency graph shows", async () => {
            // Arrange
            dependencyGraphScreenshotMock.canScreenshotBox.mockReturnValue(true)

            // Act
            await renderMenu({ node: folderNode, activeView: "dependencies" })

            // Assert
            const divider = screen.getByTestId("folder-screenshot-divider")
            expect(divider.nextElementSibling.textContent).toContain("Screenshot Folder")
            expect(dependencyGraphScreenshotMock.canScreenshotBox).toHaveBeenCalledWith(folderNode.path)
        })

        it.each([
            ["a folder in another view", folderNode, "metrics", true],
            ["a file", fileNode, "dependencies", true],
            ["a folder without a box in view", folderNode, "dependencies", false]
        ] as const)("should not offer a screenshot for %s", async (_case, node, activeView, isBoxInView) => {
            // Arrange
            dependencyGraphScreenshotMock.canScreenshotBox.mockReturnValue(isBoxInView)

            // Act
            await renderMenu({ node, activeView })

            // Assert
            expect(menu().queryByText("Screenshot Folder")).toBe(null)
        })

        it("should close the menu and take the folder's screenshot", async () => {
            // Arrange
            dependencyGraphScreenshotMock.canScreenshotBox.mockReturnValue(true)
            const { dispatchSpy } = await renderMenu({ node: folderNode, activeView: "dependencies" })

            // Act
            fireEvent.click(menu().getByText("Screenshot Folder"))

            // Assert
            expect(dispatchSpy).toHaveBeenCalledWith(setRightClickedNodeData({ value: null }))
            expect(dependencyGraphScreenshotMock.screenshotBox).toHaveBeenCalledWith(folderNode.path, folderNode.name)
        })
    })
})
