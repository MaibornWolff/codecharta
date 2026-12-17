/**
 * The CodeCharta plugin API, version 1. A plugin's `index.js` default-exports a {@link CodeChartaPlugin}.
 * See dev_docs/cc-json-2.0-plugin-lenses.md for the package and the lens it brings.
 */

export type PluginApiVersion = 1

export interface CodeChartaPlugin {
    views: PluginView[]
}

export interface PluginView {
    /** Unique within the plugin, matching `^[a-z][a-z0-9-]{0,63}$`. Part of the view's URL. */
    id: string
    /** The tab's text. */
    label: string
    /** The tab's tooltip. */
    title?: string
    /** Offers "Show in <label>" in the node context menu, which opens the view and calls `onShowNode`. */
    jumpTarget?: { icon?: string; hoverHint?: string }
    /** Setting keys mirrored into the URL, so a shared link opens the view as the sender saw it. */
    urlSettingKeys?: string[]
    /** Whether the tab is offered for the shown maps. Defaults to always. */
    isAvailable?(data: PluginData): boolean
    /** Draws the view into `element`. The returned function, if any, is called when the plugin is removed. */
    mount(element: HTMLElement, api: PluginApi): void | (() => void)
}

export interface PluginApi {
    readonly plugin: { id: string; version: string }
    readonly data: PluginDataApi
    readonly settings: PluginSettingsApi
    readonly navigate: PluginNavigationApi
    /** Prints only the view's element. */
    print(): void
}

export interface PluginDataApi {
    current(): PluginData
    /** Called with the new data whenever the shown maps, the focus, the selection or the excluded files change. Returns the unsubscribe. */
    onChange(listener: (data: PluginData) => void): () => void
}

export interface PluginSettingsApi {
    get<T = unknown>(key: string): T | undefined
    /** Persisted per plugin; JSON-serialisable values only. `undefined` deletes the setting, and its URL parameter. */
    set(key: string, value: unknown): void
    onChange(listener: (key: string, value: unknown) => void): () => void
}

export interface PluginNavigationApi {
    /** Opens a built-in view (`metrics`, `domain`, `dependencies`) or one of this plugin's views by its id. */
    toView(view: string, options?: { path?: string }): void
    /** Called when the user jumps to this view from a node's context menu. Returns the unsubscribe. */
    onShowNode(listener: (path: string) => void): () => void
}

export interface PluginData {
    /** `single`: one map; `multiple`: several maps side by side; `delta`: `files[0]` compared with `files[1]`. */
    mode: "single" | "multiple" | "delta"
    files: PluginFile[]
    focusedPath: string | null
    selectedPath: string | null
    /** The files the reader's exclude rules take off the map, by path. */
    excludedPaths: string[]
}

export interface PluginFile {
    fileName: string
    projectName: string
    /** Paths are those of the shown map, so they can be passed to `navigate`. */
    root: PluginNode
    edges: PluginEdge[]
    attributeTypes: { nodes: Record<string, AttributeType>; edges: Record<string, AttributeType> }
    attributeDescriptors: Record<string, PluginAttributeDescriptor>
    clusterings: Record<string, PluginClustering>
    /** The plugin's own lens, validated against its manifest, or null when the map carries none or an invalid one. */
    lens: PluginLens | null
}

export type AttributeType = "absolute" | "relative"

export interface PluginNode {
    name: string
    path: string
    type: "File" | "Folder"
    attributes: Record<string, number>
    children?: PluginNode[]
}

export interface PluginEdge {
    fromPath: string
    toPath: string
    attributes: Record<string, number>
    /** As the producer of the map wrote them: the edge lies on a dependency cycle, or points from a deeper to a higher layer. */
    isCyclic: boolean
    isPointingUpwards: boolean
}

export interface PluginAttributeDescriptor {
    title?: string
    description?: string
    hintLowValue?: string
    hintHighValue?: string
    link?: string
    direction?: number
    analyzers?: string[]
}

export interface PluginClustering {
    title: string
    membership: "partition" | "weighted" | "overlay"
    weightBasis?: string
    attributeTitles?: Record<string, string>
    clusters: { id: string; name: string; members: Record<string, number>; attributes?: Record<string, string | number> }[]
}

export interface PluginLens<NodeEntry = unknown, LensData = unknown> {
    dataVersion: number
    /** Entries by node path. */
    nodes: Record<string, NodeEntry>
    data?: LensData
}
