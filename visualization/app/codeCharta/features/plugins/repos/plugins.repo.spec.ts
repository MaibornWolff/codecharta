import "fake-indexeddb/auto"
import { IDBFactory } from "fake-indexeddb"
import { InstalledPlugin, PluginsRepo } from "./plugins.repo"

const plugin = (id: string, version = "1.0.0"): InstalledPlugin => ({
    manifest: { id, name: id, version, apiVersion: 1 },
    source: "export default { views: [] }",
    isEnabled: true
})

describe("PluginsRepo", () => {
    let repo: PluginsRepo

    beforeEach(() => {
        globalThis.indexedDB = new IDBFactory()
        repo = new PluginsRepo()
    })

    it("should keep saved plugins, one per id", async () => {
        // Arrange
        await repo.save(plugin("report"))
        await repo.save(plugin("security"))

        // Act
        await repo.save(plugin("report", "2.0.0"))
        const plugins = await repo.readAll()

        // Assert
        expect(plugins.map(({ manifest }) => `${manifest.id} ${manifest.version}`).sort()).toEqual(["report 2.0.0", "security 1.0.0"])
        expect(plugins[0]).not.toHaveProperty("id")
    })

    it("should keep a plugin's settings apart from another's", async () => {
        // Arrange
        await repo.saveSettings("report", { range: "1y" })

        // Act
        const reportSettings = await repo.readSettings("report")
        const otherSettings = await repo.readSettings("security")

        // Assert
        expect(reportSettings).toEqual({ range: "1y" })
        expect(otherSettings).toEqual({})
    })

    it("should forget a removed plugin along with its settings", async () => {
        // Arrange
        await repo.save(plugin("report"))
        await repo.saveSettings("report", { range: "1y" })

        // Act
        await repo.remove("report")

        // Assert
        expect(await repo.readAll()).toEqual([])
        expect(await repo.readSettings("report")).toEqual({})
    })
})
