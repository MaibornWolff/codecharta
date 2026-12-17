import { readFileSync, writeFileSync } from "node:fs"
import { zipSync } from "fflate"

const PRODUCER_FILES = ["producer/todos-producer.mjs", "producer/todosLens.mjs"]

const manifest = readFileSync("plugin.json")
const { id } = JSON.parse(manifest.toString())
const producer = Object.fromEntries(PRODUCER_FILES.map(path => [path, readFileSync(path)]))
const pluginPackage = zipSync({ "plugin.json": manifest, "index.js": readFileSync("dist/index.js"), ...producer }, { level: 9 })
writeFileSync(`dist/${id}.ccplugin`, pluginPackage)
process.stdout.write(`dist/${id}.ccplugin: ${pluginPackage.length} bytes\n`)
