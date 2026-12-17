interface PluginPackageFile {
    fileName: string
    bytes: Uint8Array
}

interface DesktopPluginsFolder {
    path: string
    readPluginFiles(): Promise<PluginPackageFile[]>
}

type DesktopWindow = Window & { codeChartaDesktop?: { pluginsFolder?: DesktopPluginsFolder } }

/** Only the desktop app has a plugins folder; its preload script hands it over. */
export function desktopPluginsFolder(): DesktopPluginsFolder | null {
    return (window as DesktopWindow).codeChartaDesktop?.pluginsFolder ?? null
}
