// Hands the page the plugins folder, the one thing of the file system a sandboxed page may read.
const { contextBridge, ipcRenderer } = require("electron")

contextBridge.exposeInMainWorld("codeChartaDesktop", {
    pluginsFolder: {
        path: ipcRenderer.sendSync("plugins:folder"),
        readPluginFiles: () => ipcRenderer.invoke("plugins:read")
    }
})
