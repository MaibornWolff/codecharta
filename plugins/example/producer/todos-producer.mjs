#!/usr/bin/env node
import { readFileSync, writeFileSync } from "node:fs"
import { join } from "node:path"
import { pathToFileURL } from "node:url"
import { parseArgs } from "node:util"
import { gunzipSync, gzipSync } from "node:zlib"
import { todosLensFileOf } from "./todosLens.mjs"

const USAGE = `Usage: node todos-producer.mjs <map.cc.json[.gz]> [--repo <folder>] [-o <todos.cc.json[.gz]>]

Counts the TODO and FIXME comments in the files of the map, reading them from the repository (default: the current
folder), and writes the TODO markers plugin's lens. Join it with your map:
  ccsh merge map.cc.json todos.cc.json -o combined.cc.json`

const GZIP_MAGIC = [0x1f, 0x8b]

const OPTIONS = /** @type {const} */ ({
    repo: { type: "string", default: "." },
    output: { type: "string", short: "o" },
    help: { type: "boolean", short: "h" }
})

/** @param {string[]} args
 * @returns {{ exitCode: number, text: string }} */
export function run(args) {
    const parsed = parsedArguments(args)
    if (!parsed || parsed.values.help || parsed.positionals.length !== 1) {
        return { exitCode: parsed?.values.help ? 0 : 1, text: USAGE }
    }
    /** @type {import("./todosLens.mjs").MapFile} */
    const map = JSON.parse(read(parsed.positionals[0]))
    const repo = parsed.values.repo
    const todos = JSON.stringify(todosLensFileOf(map, path => readOrNull(join(repo, path))))
    const output = parsed.values.output
    if (!output) {
        return { exitCode: 0, text: todos }
    }
    writeFileSync(output, output.endsWith(".gz") ? gzipSync(todos) : todos)
    return { exitCode: 0, text: `Wrote ${output}` }
}

/** @param {string[]} args */
function parsedArguments(args) {
    try {
        return parseArgs({ args, options: OPTIONS, allowPositionals: true })
    } catch {
        return null
    }
}

/** @param {string} path */
function read(path) {
    const content = readFileSync(path)
    return (content[0] === GZIP_MAGIC[0] && content[1] === GZIP_MAGIC[1] ? gunzipSync(content) : content).toString("utf8")
}

/** @param {string} path
 * @returns {string | null} */
function readOrNull(path) {
    try {
        return readFileSync(path, "utf8")
    } catch {
        return null
    }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
    const { exitCode, text } = run(process.argv.slice(2))
    ;(exitCode === 0 ? process.stdout : process.stderr).write(`${text}\n`)
    process.exitCode = exitCode
}
