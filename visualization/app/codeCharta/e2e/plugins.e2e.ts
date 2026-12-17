import { expect, type Page, test } from "@playwright/test"
import { strToU8, zipSync } from "fflate"
import { clearIndexedDB, goto } from "../../playwright.helper"
import { NavBarFolderButtonPageObject } from "../features/navBar/components/navBarFolderButton/navBarFolderButton.po"
import { ExplorerTreeLevelPageObject } from "../features/sidebarExplorer/components/explorerTreeLevel/explorerTreeLevel.po"

const FILE_WITH_PLUGIN_LENS = "./app/codeCharta/resources/sample_with_plugin_lens.cc.json"
const NOTED_FILE_PATH = "/root/bigLeaf.ts"

const NOTES_MANIFEST = {
    id: "notes",
    name: "Notes",
    version: "1.0.0",
    apiVersion: 1,
    description: "Notes on files",
    lens: {
        dataVersion: 1,
        nodeSchema: { type: "object", required: ["note"], properties: { note: { type: "string" } }, additionalProperties: false },
        dataSchema: { type: "object", required: ["title"], properties: { title: { type: "string" } }, additionalProperties: false }
    }
}

const NOTES_MODULE = `
const line = (element, testId, text) => {
    const paragraph = document.createElement("p")
    paragraph.dataset.testid = testId
    paragraph.textContent = text
    element.append(paragraph)
    return paragraph
}

export default {
    views: [
        {
            id: "list",
            label: "Notes",
            jumpTarget: {},
            isAvailable: data => data.files.some(file => file.lens !== null),
            mount(element, api) {
                const lens = () => api.data.current().files[0]?.lens
                line(element, "notes-title", lens()?.data.title ?? "no notes")
                const shown = line(element, "notes-shown-node", "")
                const count = line(element, "notes-count", String(api.settings.get("count") ?? 0))
                const button = document.createElement("button")
                button.dataset.testid = "notes-count-up"
                button.textContent = "Count"
                button.onclick = () => api.settings.set("count", (api.settings.get("count") ?? 0) + 1)
                element.append(button)
                const stopSettings = api.settings.onChange((key, value) => { if (key === "count") count.textContent = String(value) })
                const stopShowNode = api.navigate.onShowNode(path => { shown.textContent = path + ": " + lens()?.nodes[path]?.note })
                return () => { stopSettings(); stopShowNode() }
            }
        }
    ]
}
`

function notesPackage() {
    return Buffer.from(zipSync({ "plugin.json": strToU8(JSON.stringify(NOTES_MANIFEST)), "index.js": strToU8(NOTES_MODULE) }))
}

async function importNotesPlugin(page: Page) {
    await page.getByTestId("plugins-button").click()
    await page
        .getByTestId("plugin-import-input")
        .setInputFiles({ name: "notes.ccplugin", mimeType: "application/zip", buffer: notesPackage() })
    await expect(page.getByTestId("plugin-import-confirmation")).toContainText("Notes 1.0.0")
    await page.getByTestId("plugin-import-confirm").click()
    await expect(page.getByTestId("plugin-notes")).toContainText("reads its lens, data version 1")
    await page.getByTestId("plugin-manager-dialog").getByRole("button", { name: "Close", exact: true }).click()
}

const notesTab = (page: Page) => page.getByTestId("view-switcher-plugin/notes/list")

test.describe("Plugins", () => {
    test.beforeEach(async ({ page }) => {
        await goto(page)
    })

    test.afterEach(async ({ page }) => {
        await clearIndexedDB(page)
    })

    test("should warn about a map's plugin lens until its plugin is installed, then show the plugin's view", async ({ page }) => {
        // Act
        await new NavBarFolderButtonPageObject(page).openFiles([FILE_WITH_PLUGIN_LENS])

        // Assert
        await expect(page.locator(".toast .alert-warning")).toContainText("carries data for the plugin notes, which is not installed")
        await expect(notesTab(page)).toHaveCount(0)

        // Act
        await importNotesPlugin(page)
        await notesTab(page).click()

        // Assert
        await expect(page).toHaveURL(/#\/plugin\/notes\/list/)
        await expect(page.getByTestId("notes-title")).toHaveText("Release notes")
    })

    test("should jump from a node's context menu into the plugin's view", async ({ page }) => {
        // Arrange
        await new NavBarFolderButtonPageObject(page).openFiles([FILE_WITH_PLUGIN_LENS])
        await importNotesPlugin(page)

        // Act
        await new ExplorerTreeLevelPageObject(page).openContextMenu(NOTED_FILE_PATH)
        await page.getByText("Show in Notes").click()

        // Assert
        await expect(page.getByTestId("notes-shown-node")).toHaveText(`${NOTED_FILE_PATH}: Owned by the web team`)
    })

    test("should keep a plugin's settings over a reload and drop the plugin when removed", async ({ page }) => {
        // Arrange
        await new NavBarFolderButtonPageObject(page).openFiles([FILE_WITH_PLUGIN_LENS])
        await importNotesPlugin(page)
        await notesTab(page).click()
        await page.getByTestId("notes-count-up").click()
        await page.getByTestId("notes-count-up").click()
        await expect(page.getByTestId("notes-count")).toHaveText("2")

        // Act
        await page.reload()

        // Assert
        await expect(page.getByTestId("notes-count")).toHaveText("2", { timeout: 60_000 })

        // Act
        await page.getByTestId("plugins-button").click()
        await page.getByTestId("plugin-remove-notes").click()

        // Assert
        await expect(page.getByTestId("plugin-notes")).toHaveCount(0)
        await expect(notesTab(page)).toHaveCount(0)
    })
})
