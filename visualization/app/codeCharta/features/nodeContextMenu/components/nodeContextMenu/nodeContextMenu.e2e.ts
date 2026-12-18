import { expect, test } from "@playwright/test"
import { clearIndexedDB, goto } from "../../../../../playwright.helper"
import { CodeMapPageObject } from "../../../../features/codeMap/codeMap.po"
import { ExplorerTreeLevelPageObject } from "../../../sidebarExplorer/components/explorerTreeLevel/explorerTreeLevel.po"
import { NodeContextMenuPageObject } from "./nodeContextMenu.po"

test.describe("NodeContextMenu", () => {
    test.beforeEach(async ({ page }) => {
        await goto(page)
    })

    test.afterEach(async ({ page }) => {
        await clearIndexedDB(page)
    })

    test("right clicking a folder should open a context menu with color options", async ({ page }) => {
        const contextMenu = new NodeContextMenuPageObject(page)
        const explorerTreeLevel = new ExplorerTreeLevelPageObject(page)

        await explorerTreeLevel.openContextMenu("/root")

        await contextMenu.hasColorButtons()
        await expect(page.locator(".colorButton").first()).toBeVisible()
    })

    test("right clicking a node in the explorer should not show the show-in-explorer entry", async ({ page }) => {
        const contextMenu = new NodeContextMenuPageObject(page)
        const explorerTreeLevel = new ExplorerTreeLevelPageObject(page)

        await explorerTreeLevel.openContextMenu("/root")

        await contextMenu.isOpened()
        await expect(page.locator("#codemap-context-menu").getByText("Show in Explorer")).toHaveCount(0)
    })

    test("clicking the map should close open node context menu", async ({ page }) => {
        const contextMenu = new NodeContextMenuPageObject(page)
        const explorerTreeLevel = new ExplorerTreeLevelPageObject(page)
        const codeMap = new CodeMapPageObject(page)

        await explorerTreeLevel.openContextMenu("/root")

        await contextMenu.isOpened()

        await codeMap.clickMap()
        await contextMenu.isClosed()
    })

    test("right clicking the map should close open node context menu already on mousedown", async ({ page }) => {
        const contextMenu = new NodeContextMenuPageObject(page)
        const explorerTreeLevel = new ExplorerTreeLevelPageObject(page)
        const codeMap = new CodeMapPageObject(page)

        await explorerTreeLevel.openContextMenu("/root")

        await contextMenu.isOpened()

        await codeMap.rightClickMouseDownOnMap()
        await contextMenu.isClosed()
    })

    test("zoom in and out or using mouse wheel on the map should close open node context menu", async ({ page }) => {
        const contextMenu = new NodeContextMenuPageObject(page)
        const explorerTreeLevel = new ExplorerTreeLevelPageObject(page)
        const codeMap = new CodeMapPageObject(page)

        await explorerTreeLevel.openContextMenu("/root")

        await contextMenu.isOpened()

        await codeMap.mouseWheelWithinMap()
        await contextMenu.isClosed()
    })

    test("should remove a file excluded from the explorer from the tree-view", async ({ page }) => {
        const contextMenu = new NodeContextMenuPageObject(page)
        const explorerTreeLevel = new ExplorerTreeLevelPageObject(page)
        const filePath = "/root/sample1.cc.json/ParentLeaf/smallLeaf.html"

        await explorerTreeLevel.openFolder("/root/sample1.cc.json")
        await explorerTreeLevel.openFolder("/root/sample1.cc.json/ParentLeaf")
        await explorerTreeLevel.openContextMenu(filePath)
        await contextMenu.exclude()

        await expect(explorerTreeLevel.node(filePath)).toHaveCount(0)
    })
})
