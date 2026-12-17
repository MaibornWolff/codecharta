import { afterEach, describe, expect, it } from "vitest"
import plugin from "./index.ts"
import { fakePluginApi, pluginDataOf, todosFileOf } from "./testing/fakePluginApi.ts"
import { SORT_SETTING, todosView } from "./todosView.ts"

const FILE = todosFileOf({
    "/root/src/cart.ts": { todos: 1, fixmes: 2 },
    "/root/src/order.ts": { todos: 4, fixmes: 0 }
})

function mount(settings: Record<string, unknown> = {}, data = pluginDataOf([FILE])) {
    const element = document.createElement("div")
    document.body.append(element)
    const host = fakePluginApi(data, settings)
    const unmount = todosView.mount(element, host.api) as () => void
    return { element, host, unmount }
}

const pathsIn = (element: HTMLElement) => [...element.querySelectorAll("tbody td:first-child")].map(cell => cell.textContent)
const shownPathIn = (element: HTMLElement) => element.querySelector(".todos-shown td")?.textContent

describe("todosView", () => {
    afterEach(() => document.body.replaceChildren())

    it("should be the plugin's only view", () => {
        // Assert
        expect(plugin.views).toEqual([todosView])
    })

    it("should list the marked files of the map with their summary", () => {
        // Act
        const { element } = mount()

        // Assert
        expect(element.querySelector("h2")?.textContent).toBe("Shop")
        expect(element.querySelector("p")?.textContent).toBe("7 markers in 2 of 10 scanned files")
        expect(pathsIn(element)).toEqual(["/root/src/order.ts", "/root/src/cart.ts"])
    })

    it("should keep the chosen sort order as a setting and redraw with it", () => {
        // Arrange
        const { element, host } = mount()
        const select = element.querySelector("select") as HTMLSelectElement

        // Act
        select.value = "fixmes"
        select.dispatchEvent(new Event("change"))

        // Assert
        expect(host.api.settings.get(SORT_SETTING)).toBe("fixmes")
        expect(pathsIn(element)).toEqual(["/root/src/cart.ts", "/root/src/order.ts"])
    })

    it("should open a file on the map when its path is clicked", () => {
        // Arrange
        const { element, host } = mount()

        // Act
        element.querySelector<HTMLButtonElement>("tbody button")?.click()

        // Assert
        expect(host.api.navigate.toView).toHaveBeenCalledWith("metrics", { path: "/root/src/order.ts" })
    })

    it("should mark the selected file, and the file a jump from the map shows", () => {
        // Arrange
        const { element, host } = mount({}, pluginDataOf([FILE], { selectedPath: "/root/src/order.ts" }))
        const selected = shownPathIn(element)

        // Act
        host.showNode("/root/src/cart.ts")

        // Assert
        expect(selected).toBe("/root/src/order.ts")
        expect(shownPathIn(element)).toBe("/root/src/cart.ts")
    })

    it("should redraw when the shown maps or the excluded files change", () => {
        // Arrange
        const { element, host } = mount()

        // Act
        host.emitData(pluginDataOf([FILE], { excludedPaths: ["/root/src/order.ts"] }))

        // Assert
        expect(pathsIn(element)).toEqual(["/root/src/cart.ts"])
    })

    it("should count a single marker in the singular", () => {
        // Act
        const { element } = mount({}, pluginDataOf([todosFileOf({ "/root/src/cart.ts": { todos: 1, fixmes: 0 } }, 1)]))

        // Assert
        expect(element.querySelector("p")?.textContent).toBe("1 marker in 1 of 1 scanned files")
    })

    it("should tell how to bring the markers when no shown map carries them", () => {
        // Act
        const { element } = mount({}, pluginDataOf([todosFileOf(null)]))

        // Assert
        expect(element.textContent).toContain("Run the producer")
        expect(element.querySelector("table")).toBeNull()
    })

    it("should print through the host", () => {
        // Arrange
        const { element, host } = mount()

        // Act
        element.querySelector<HTMLButtonElement>(".todos-toolbar button")?.click()

        // Assert
        expect(host.api.print).toHaveBeenCalled()
    })

    it("should stop following the host once unmounted", () => {
        // Arrange
        const { element, host, unmount } = mount()

        // Act
        unmount()
        host.emitData(pluginDataOf([todosFileOf({})]))

        // Assert
        expect(pathsIn(element)).toEqual(["/root/src/order.ts", "/root/src/cart.ts"])
    })
})
