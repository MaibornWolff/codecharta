// main.js

// Modules to control application life and create native browser window
const { app, BrowserWindow, ipcMain, shell } = require("electron")
const fs = require("fs/promises")
const path = require("path")

const PLUGIN_FILE_EXTENSION = ".ccplugin"

// Only Windows reads .ico; elsewhere Electron fails to decode it and the window ends up iconless.
const windowIconFile = process.platform === "win32" ? "icon.ico" : "icon.png"

const createWindow = () => {
    // Create the browser window.
    const mainWindow = new BrowserWindow({
        width: 1400,
        height: 900,
        icon: path.join(__dirname, "codeCharta/assets", windowIconFile),
        webPreferences: { preload: path.join(__dirname, "preload.js") }
    })

    // open links in web browser instead of in electron
    mainWindow.webContents.setWindowOpenHandler(({ url }) => {
        shell.openExternal(url)
        return { action: "deny" }
    })

    // and load the index.html of the app
    mainWindow.loadFile(path.join(__dirname, "index.html"))

    // Open the DevTools.
    // mainWindow.webContents.openDevTools()
}

app.enableSandbox()

const pluginsFolder = () => path.join(app.getPath("userData"), "plugins")

async function readPluginFiles() {
    await fs.mkdir(pluginsFolder(), { recursive: true })
    const fileNames = (await fs.readdir(pluginsFolder())).filter(fileName => fileName.endsWith(PLUGIN_FILE_EXTENSION))
    return Promise.all(
        fileNames.map(async fileName => ({ fileName, bytes: new Uint8Array(await fs.readFile(path.join(pluginsFolder(), fileName))) }))
    )
}

ipcMain.on("plugins:folder", event => {
    event.returnValue = pluginsFolder()
})
ipcMain.handle("plugins:read", () => readPluginFiles())

// This method will be called when Electron has finished
// initialization and is ready to create browser windows.
// Some APIs can only be used after this event occurs.
app.whenReady().then(() => {
    createWindow()

    app.on("activate", () => {
        // On macOS it's common to re-create a window in the app when the
        // dock icon is clicked and there are no other windows open.
        if (BrowserWindow.getAllWindows().length === 0) {
            createWindow()
        }
    })
})

// Quit when all windows are closed, except on macOS. There, it's common
// for applications and their menu bar to stay active until the user quits
// explicitly with Cmd + Q.
app.on("window-all-closed", () => {
    if (process.platform !== "darwin") {
        app.quit()
    }
})
