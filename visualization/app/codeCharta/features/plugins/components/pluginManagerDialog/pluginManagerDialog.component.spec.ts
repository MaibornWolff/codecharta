import { signal } from "@angular/core"
import { fireEvent, render, screen } from "@testing-library/angular"
import { PluginManifest } from "../../model/pluginManifest"
import { PluginEntry, PluginRegistryStore } from "../../stores/pluginRegistry.store"
import { PluginManagerDialogComponent } from "./pluginManagerDialog.component"

const manifestOf = (id: string, version = "1.0.0", extra: Partial<PluginManifest> = {}): PluginManifest => ({
    id,
    name: `Plugin ${id}`,
    version,
    apiVersion: 1,
    ...extra
})

const entry = (manifest: PluginManifest, change: Partial<PluginEntry> = {}): PluginEntry => ({
    manifest,
    origin: "imported",
    isEnabled: true,
    problem: null,
    ...change
})

describe("PluginManagerDialogComponent", () => {
    let registry: {
        plugins: ReturnType<typeof signal<PluginEntry[]>>
        folderProblems: ReturnType<typeof signal<string[]>>
        prepareImport: jest.Mock
        install: jest.Mock
        setEnabled: jest.Mock
        remove: jest.Mock
    }

    async function setup(plugins: PluginEntry[] = []) {
        registry = {
            plugins: signal(plugins),
            folderProblems: signal([]),
            prepareImport: jest.fn(),
            install: jest.fn(async () => undefined),
            setEnabled: jest.fn(async () => undefined),
            remove: jest.fn(async () => undefined)
        }
        return render(PluginManagerDialogComponent, { providers: [{ provide: PluginRegistryStore, useValue: registry }] })
    }

    async function chooseFile(fileName = "report.ccplugin") {
        const input = screen.getByTestId("plugin-import-input") as HTMLInputElement
        const file = new File(["zip"], fileName)
        file.arrayBuffer = async () => new ArrayBuffer(3)
        Object.defineProperty(input, "files", { value: [file], configurable: true })
        fireEvent.change(input)
        await new Promise(resolve => setTimeout(resolve))
    }

    it("should list the installed plugins with their version, lens and problem", async () => {
        // Act
        await setup([
            entry(manifestOf("report", "1.2.0", { description: "Health report", lens: { dataVersion: 3 } }), { problem: "failed" }),
            entry(manifestOf("tree"), { origin: "folder" })
        ])

        // Assert
        const report = screen.getByTestId("plugin-report").textContent
        expect(report).toContain("Plugin report")
        expect(report).toContain("1.2.0")
        expect(report).toContain("Health report")
        expect(report).toContain("data version 3")
        expect(screen.getByTestId("plugin-problem-report").textContent).toBe("failed")
        expect(screen.getByTestId("plugin-tree").textContent).toContain("From the plugins folder")
        expect(screen.queryByTestId("plugin-remove-tree")).toBeNull()
    })

    it("should say when no plugin is installed", async () => {
        // Act
        await setup()

        // Assert
        expect(screen.getByTestId("plugin-list").textContent).toContain("No plugin is installed.")
    })

    it("should ask before importing a package, naming the version it replaces, and install it on confirmation", async () => {
        // Arrange
        const { fixture } = await setup()
        const pluginPackage = { manifest: manifestOf("report", "2.0.0"), source: "code" }
        registry.prepareImport.mockReturnValue({ pluginPackage, replaced: manifestOf("report") })

        // Act
        await chooseFile()
        fixture.detectChanges()
        const confirmation = screen.getByTestId("plugin-import-confirmation").textContent
        fireEvent.click(screen.getByTestId("plugin-import-confirm"))

        // Assert
        expect(confirmation).toContain("Plugin report 2.0.0")
        expect(confirmation).toContain("runs code with full access")
        expect(confirmation).toContain("It replaces version 1.0.0.")
        expect(registry.install).toHaveBeenCalledWith(pluginPackage)
    })

    it("should name the file a package could not be read from", async () => {
        // Arrange
        const { fixture } = await setup()
        registry.prepareImport.mockImplementation(() => {
            throw new Error("plugin.json is missing.")
        })

        // Act
        await chooseFile("broken.ccplugin")
        fixture.detectChanges()

        // Assert
        expect(screen.getByTestId("plugin-import-problem").textContent).toBe("broken.ccplugin: plugin.json is missing.")
        expect(screen.queryByTestId("plugin-import-confirmation")).toBeNull()
    })

    it("should turn a plugin off and remove it", async () => {
        // Arrange
        await setup([entry(manifestOf("report"))])

        // Act
        fireEvent.click(screen.getByTestId("plugin-toggle-report"))
        fireEvent.click(screen.getByTestId("plugin-remove-report"))

        // Assert
        expect(registry.setEnabled).toHaveBeenCalledWith("report", false)
        expect(registry.remove).toHaveBeenCalledWith("report")
    })

    it("should say which plugin brings no lens and leave out a missing description", async () => {
        // Act
        await setup([entry(manifestOf("report"))])

        // Assert
        expect(screen.getByTestId("plugin-report").textContent).toContain("brings no lens")
        expect(screen.getByTestId("plugin-report").querySelectorAll("p")).toHaveLength(1)
    })

    it("should drop a pending import when cancelled or closed", async () => {
        // Arrange
        const { fixture } = await setup()
        registry.prepareImport.mockReturnValue({ pluginPackage: { manifest: manifestOf("report"), source: "" }, replaced: null })
        const dialog = screen.getByTestId("plugin-manager-dialog") as HTMLDialogElement
        dialog.close = jest.fn()
        await chooseFile()
        fixture.detectChanges()
        const offeredWithoutReplacing = screen.getByTestId("plugin-import-confirmation").textContent

        // Act
        fireEvent.click(screen.getByText("Cancel"))
        fixture.detectChanges()
        const afterCancel = screen.queryByTestId("plugin-import-confirmation")
        await chooseFile()
        fireEvent.click(screen.getByText("Close"))
        fixture.detectChanges()

        // Assert
        expect(offeredWithoutReplacing).not.toContain("It replaces")
        expect(afterCancel).toBeNull()
        expect(screen.queryByTestId("plugin-import-confirmation")).toBeNull()
        expect(dialog.close).toHaveBeenCalled()
        expect(registry.install).not.toHaveBeenCalled()
    })

    it("should do nothing when no file was chosen", async () => {
        // Arrange
        await setup()
        const input = screen.getByTestId("plugin-import-input") as HTMLInputElement
        Object.defineProperty(input, "files", { value: [], configurable: true })

        // Act
        fireEvent.change(input)

        // Assert
        expect(registry.prepareImport).not.toHaveBeenCalled()
    })

    it("should name the desktop plugins folder and the files in it that could not be read", async () => {
        // Arrange
        Object.assign(window, { codeChartaDesktop: { pluginsFolder: { path: "/home/me/plugins", readPluginFiles: jest.fn() } } })

        // Act
        const { fixture } = await setup()
        registry.folderProblems.set(["broken.ccplugin: no zip"])
        fixture.detectChanges()

        // Assert
        expect(screen.getByText("Plugins in /home/me/plugins start with CodeCharta.")).not.toBeNull()
        expect(screen.getByText("broken.ccplugin: no zip")).not.toBeNull()
        Object.assign(window, { codeChartaDesktop: undefined })
    })
})
