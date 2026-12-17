import { CCFile, ClusteringData, CodeMapNode, Edge, NodeType, PluginLensesData } from "../../../model/codeCharta.model"
import { FileSelectionState, FileState } from "../../../model/files/files"
import { getUpdatedPath } from "../../../util/nodePathHelper"
import { PluginClustering, PluginData, PluginEdge, PluginFile, PluginLens, PluginNode } from "../model/pluginApi"

/** A shown map in the plugin's terms, still carrying every plugin's lens: each plugin sees only its own. */
interface ShownFile {
    file: Omit<PluginFile, "lens">
    pluginLenses: PluginLensesData
}

export interface ShownFiles {
    mode: PluginData["mode"]
    files: ShownFile[]
}

type PathOf = (path: string) => string

const KEEP_PATH: PathOf = path => path

const shownFileCache = new WeakMap<CCFile, Map<boolean, ShownFile>>()

export function shownFilesOf(fileStates: FileState[]): ShownFiles {
    const visible = fileStates.filter(fileState => fileState.selectedAs !== FileSelectionState.None)
    const reference = visible.find(fileState => fileState.selectedAs === FileSelectionState.Reference)
    if (reference) {
        const comparison = visible.filter(fileState => fileState.selectedAs === FileSelectionState.Comparison)
        return { mode: "delta", files: [reference, ...comparison].map(fileState => shownFileOf(fileState.file, false)) }
    }
    const isSideBySide = visible.length > 1
    return { mode: isSideBySide ? "multiple" : "single", files: visible.map(fileState => shownFileOf(fileState.file, isSideBySide)) }
}

/** What the reader has picked on the map, as plugins see it. */
type ReaderView = Pick<PluginData, "focusedPath" | "selectedPath" | "excludedPaths">

export function pluginDataOf(
    shownFiles: ShownFiles,
    pluginLensOf: (pluginLenses: PluginLensesData, fileName: string) => PluginLens | null,
    readerView: ReaderView
): PluginData {
    return {
        mode: shownFiles.mode,
        files: shownFiles.files.map(({ file, pluginLenses }) => ({ ...file, lens: pluginLensOf(pluginLenses, file.fileName) })),
        ...readerView
    }
}

/** The leaves the exclude rules took off the decorated map, which has the shown paths. */
export function excludedPathsOf(decoratedMap: CodeMapNode | undefined): string[] {
    return decoratedMap ? excludedLeavesBelow(decoratedMap) : []
}

function excludedLeavesBelow(node: CodeMapNode): string[] {
    if (node.children) {
        return node.children.flatMap(excludedLeavesBelow)
    }
    return node.isExcluded ? [node.path] : []
}

function shownFileOf(file: CCFile, isSideBySide: boolean): ShownFile {
    const byLayout = shownFileCache.get(file) ?? new Map<boolean, ShownFile>()
    shownFileCache.set(file, byLayout)
    const cached = byLayout.get(isSideBySide)
    if (cached) {
        return cached
    }
    const shown = toShownFile(file, isSideBySide ? path => getUpdatedPath(file.fileMeta.fileName, path) : KEEP_PATH)
    byLayout.set(isSideBySide, shown)
    return shown
}

function toShownFile(file: CCFile, pathOf: PathOf): ShownFile {
    const { fileSettings } = file.settings
    return {
        file: {
            fileName: file.fileMeta.fileName,
            projectName: file.fileMeta.projectName,
            root: toPluginNode(file.map, pathOf),
            edges: fileSettings.edges.map(edge => toPluginEdge(edge, pathOf)),
            attributeTypes: { nodes: { ...fileSettings.attributeTypes.nodes }, edges: { ...fileSettings.attributeTypes.edges } },
            attributeDescriptors: { ...fileSettings.attributeDescriptors },
            clusterings: mapValues(fileSettings.clusterings ?? {}, clustering => toPluginClustering(clustering, pathOf))
        },
        pluginLenses: mapValues(fileSettings.pluginLenses ?? {}, lens => ({ ...lens, nodes: rekeyed(lens.nodes, pathOf) }))
    }
}

function toPluginNode(node: CodeMapNode, pathOf: PathOf): PluginNode {
    const pluginNode: PluginNode = {
        name: node.name,
        path: pathOf(node.path),
        type: node.type === NodeType.FILE ? "File" : "Folder",
        attributes: { ...node.attributes }
    }
    return node.children ? { ...pluginNode, children: node.children.map(child => toPluginNode(child, pathOf)) } : pluginNode
}

function toPluginEdge(edge: Edge, pathOf: PathOf): PluginEdge {
    return {
        fromPath: pathOf(edge.fromNodeName),
        toPath: pathOf(edge.toNodeName),
        attributes: { ...edge.attributes },
        isCyclic: edge.isCyclic ?? false,
        isPointingUpwards: edge.isPointingUpwards ?? false
    }
}

function toPluginClustering(clustering: ClusteringData, pathOf: PathOf): PluginClustering {
    return {
        ...clustering,
        clusters: clustering.clusters.map(cluster => ({ ...cluster, members: rekeyed(cluster.members, pathOf) }))
    }
}

function rekeyed<T>(byPath: Record<string, T>, pathOf: PathOf): Record<string, T> {
    return pathOf === KEEP_PATH ? byPath : Object.fromEntries(Object.entries(byPath).map(([path, value]) => [pathOf(path), value]))
}

function mapValues<T, R>(record: Record<string, T>, transform: (value: T) => R): Record<string, R> {
    return Object.fromEntries(Object.entries(record).map(([key, value]) => [key, transform(value)]))
}
