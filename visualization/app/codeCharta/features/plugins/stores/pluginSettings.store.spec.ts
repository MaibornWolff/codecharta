import { TestBed } from "@angular/core/testing"
import { QueryParamsService } from "../../../util/queryParameter/queryParams.service"
import { PluginsRepo } from "../repos/plugins.repo"
import { PluginSettingsStore } from "./pluginSettings.store"

describe("PluginSettingsStore", () => {
    let store: PluginSettingsStore
    let repo: { readSettings: jest.Mock; saveSettings: jest.Mock }
    let queryParams: { getParameter: jest.Mock; writeParameter: jest.Mock; removeParameter: jest.Mock }

    beforeEach(() => {
        repo = { readSettings: jest.fn(async () => ({ range: "1y", section: "risk" })), saveSettings: jest.fn(async () => undefined) }
        queryParams = { getParameter: jest.fn(() => null), writeParameter: jest.fn(), removeParameter: jest.fn() }
        TestBed.configureTestingModule({
            providers: [
                { provide: PluginsRepo, useValue: repo },
                { provide: QueryParamsService, useValue: queryParams }
            ]
        })
        store = TestBed.inject(PluginSettingsStore)
    })

    it("should give a plugin the settings it saved", async () => {
        // Arrange
        await store.load("report", [])

        // Act
        const range = store.apiFor("report").get("range")

        // Assert
        expect(range).toBe("1y")
        expect(repo.readSettings).toHaveBeenCalledWith("report")
    })

    it("should let a URL setting win over the saved one, and read a value that is no JSON as text", async () => {
        // Arrange
        queryParams.getParameter.mockImplementation(
            (name: string) => ({ "p.report.range": '"3m"', "p.report.section": "health" })[name] ?? null
        )

        // Act
        await store.load("report", ["range", "section"])

        // Assert
        expect(store.apiFor("report").get("range")).toBe("3m")
        expect(store.apiFor("report").get("section")).toBe("health")
    })

    it("should save a changed setting, tell the listeners and mirror only URL settings into the URL", async () => {
        // Arrange
        await store.load("report", ["range"])
        const api = store.apiFor("report")
        const listener = jest.fn()
        api.onChange(listener)

        // Act
        api.set("range", "6m")
        api.set("section", "health")

        // Assert
        expect(api.get("range")).toBe("6m")
        expect(repo.saveSettings).toHaveBeenLastCalledWith("report", { range: "6m", section: "health" })
        expect(queryParams.writeParameter).toHaveBeenCalledTimes(1)
        expect(queryParams.writeParameter).toHaveBeenCalledWith("p.report.range", '"6m"')
        expect(listener).toHaveBeenCalledWith("section", "health")
    })

    it("should delete a setting set to undefined, from the saved settings and from the URL", async () => {
        // Arrange
        await store.load("report", ["range"])
        const api = store.apiFor("report")
        const listener = jest.fn()
        api.onChange(listener)

        // Act
        api.set("range", undefined)

        // Assert
        expect(api.get("range")).toBeUndefined()
        expect(repo.saveSettings).toHaveBeenLastCalledWith("report", { section: "risk" })
        expect(queryParams.removeParameter).toHaveBeenCalledWith("p.report.range")
        expect(queryParams.writeParameter).not.toHaveBeenCalled()
        expect(listener).toHaveBeenCalledWith("range", undefined)
    })

    it("should stop telling a listener that unsubscribed", async () => {
        // Arrange
        await store.load("report", [])
        const api = store.apiFor("report")
        const listener = jest.fn()
        const unsubscribe = api.onChange(listener)

        // Act
        unsubscribe()
        api.set("range", "6m")

        // Assert
        expect(listener).not.toHaveBeenCalled()
    })

    it("should start a forgotten plugin's settings empty", async () => {
        // Arrange
        await store.load("report", [])

        // Act
        store.forget("report")

        // Assert
        expect(store.apiFor("report").get("range")).toBeUndefined()
    })
})
