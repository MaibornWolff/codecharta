import type { PluginApi, PluginFile, PluginView } from "@codecharta/plugin-api"
import { node } from "./dom.ts"
import { hasTodos, SORT_KEYS, type SortKey, sortKeyOf, summaryOf, type TodoRow, todoRowsOf } from "./todoRows.ts"

export const SORT_SETTING = "sortBy"

const SORT_LABELS: Record<SortKey, string> = { total: "Most markers", todos: "Most TODOs", fixmes: "Most FIXMEs", path: "Path" }

const STYLE = `
.todos { padding: 1rem 1.5rem; font-size: 0.875rem; }
.todos-toolbar { display: flex; gap: 0.75rem; align-items: center; margin-bottom: 1rem; }
.todos select, .todos button { font: inherit; padding: 0.25rem 0.5rem; border: 1px solid var(--color-base-300, #d1d5db); border-radius: 0.25rem; background: none; color: inherit; cursor: pointer; }
.todos h2 { font-size: 1.125rem; font-weight: 600; margin: 1rem 0 0.25rem; }
.todos table { border-collapse: collapse; margin-top: 0.5rem; }
.todos th, .todos td { padding: 0.25rem 0.75rem; border-bottom: 1px solid var(--color-base-300, #d1d5db); text-align: right; }
.todos th:first-child, .todos td:first-child { text-align: left; }
.todos td button { border: none; padding: 0; text-decoration: underline; }
.todos tr.todos-shown { background: var(--color-base-200, #f9fafb); font-weight: 600; }
@media print { .todos-toolbar { display: none; } }
`

export const todosView: PluginView = {
    id: "list",
    label: "TODOs",
    title: "Files with TODO and FIXME comments",
    jumpTarget: { hoverHint: "Show the file's TODO and FIXME comments" },
    urlSettingKeys: [SORT_SETTING],
    isAvailable: hasTodos,
    mount: mountTodos
}

function mountTodos(element: HTMLElement, api: PluginApi): () => void {
    let shownPath: string | null = null
    const sortSelect = sortSelectOf(api)
    const sections = node("div")
    const render = () => {
        sortSelect.value = currentSortKey(api)
        sections.replaceChildren(...fileSectionsOf(api, shownPath))
        sections.querySelector(".todos-shown")?.scrollIntoView?.({ block: "nearest" })
    }
    element.replaceChildren(
        node("style", { textContent: STYLE }),
        node("div", { className: "todos" }, toolbarOf(api, sortSelect), sections)
    )
    render()

    const unsubscribes = [
        api.data.onChange(render),
        api.settings.onChange(key => key === SORT_SETTING && render()),
        api.navigate.onShowNode(path => {
            shownPath = path
            render()
        })
    ]
    return () => {
        for (const unsubscribe of unsubscribes) {
            unsubscribe()
        }
    }
}

function currentSortKey(api: PluginApi): SortKey {
    return sortKeyOf(api.settings.get(SORT_SETTING))
}

function sortSelectOf(api: PluginApi): HTMLSelectElement {
    const options = SORT_KEYS.map(key => node("option", { value: key, textContent: SORT_LABELS[key] }))
    const select = node("select", { title: "Sort the files" }, ...options)
    select.addEventListener("change", () => api.settings.set(SORT_SETTING, select.value))
    return select
}

function toolbarOf(api: PluginApi, sortSelect: HTMLSelectElement): HTMLElement {
    const printButton = node("button", { type: "button", textContent: "Print" })
    printButton.addEventListener("click", () => api.print())
    return node("div", { className: "todos-toolbar" }, node("label", {}, "Sort ", sortSelect), printButton)
}

function fileSectionsOf(api: PluginApi, shownPath: string | null): HTMLElement[] {
    const data = api.data.current()
    const filesWithLens = data.files.filter(file => file.lens !== null)
    if (filesWithLens.length === 0) {
        return [node("p", { textContent: "The shown maps carry no TODO markers. Run the producer and merge its output into your map." })]
    }
    const highlightedPath = shownPath ?? data.selectedPath
    return filesWithLens.map(file => {
        const rows = todoRowsOf(file, data.excludedPaths, currentSortKey(api))
        return fileSectionOf(file, rows, row => rowOf(row, row.path === highlightedPath, api))
    })
}

function fileSectionOf(file: PluginFile, rows: TodoRow[], rowElementOf: (row: TodoRow) => HTMLElement): HTMLElement {
    const { markers, markedFiles, scannedFiles } = summaryOf(file, rows)
    const heading = node("h2", { textContent: file.projectName || file.fileName })
    const summary = node("p", { textContent: `${countOf(markers, "marker")} in ${markedFiles} of ${scannedFiles} scanned files` })
    const head = node("thead", {}, node("tr", {}, ...["File", "TODO", "FIXME"].map(title => node("th", { textContent: title }))))
    return node("section", {}, heading, summary, node("table", {}, head, node("tbody", {}, ...rows.map(rowElementOf))))
}

function countOf(count: number, noun: string): string {
    return `${count} ${noun}${count === 1 ? "" : "s"}`
}

function rowOf(row: TodoRow, isShown: boolean, api: PluginApi): HTMLElement {
    const pathButton = node("button", { type: "button", textContent: row.path, title: "Show on the map" })
    pathButton.addEventListener("click", () => api.navigate.toView("metrics", { path: row.path }))
    const cells = [
        node("td", {}, pathButton),
        node("td", { textContent: String(row.todos) }),
        node("td", { textContent: String(row.fixmes) })
    ]
    return node("tr", { className: isShown ? "todos-shown" : "" }, ...cells)
}
