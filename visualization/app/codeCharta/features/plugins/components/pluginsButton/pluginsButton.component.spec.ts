import { signal } from "@angular/core"
import { fireEvent, render, screen } from "@testing-library/angular"
import { PluginRegistryStore } from "../../stores/pluginRegistry.store"
import { PluginsButtonComponent } from "./pluginsButton.component"

describe("PluginsButtonComponent", () => {
    it("should open the plugin manager", async () => {
        // Arrange
        await render(PluginsButtonComponent, {
            providers: [{ provide: PluginRegistryStore, useValue: { plugins: signal([]), folderProblems: signal([]) } }]
        })
        const dialog = screen.getByTestId("plugin-manager-dialog") as HTMLDialogElement
        dialog.showModal = jest.fn()

        // Act
        fireEvent.click(screen.getByTestId("plugins-button"))

        // Assert
        expect(dialog.showModal).toHaveBeenCalled()
    })
})
