import { Vector3 } from "three"
import Rectangle from "./rectangle"

export type Scaling = {
    x: number
    y: number
    z: number
}

export enum LayoutAlgorithm {
    SquarifiedTreeMap = "Squarified TreeMap",
    StreetMap = "StreetMap",
    TreeMapStreet = "TreeMapStreet",
    Sunburst = "Sunburst",
    RadialTreeMap = "Radial TreeMap"
}

export type ClusterMembership = "partition" | "weighted" | "overlay"

export type ClusterAttributes = Record<string, string | number>

export interface ClusterData {
    id: string
    name: string
    /** Weight by file path, re-keyed from node id when the file loads, like the other lenses' per-node data. */
    members: Record<string, number>
    attributes?: ClusterAttributes
}

export interface ClusteringData {
    title: string
    membership: ClusterMembership
    clusters: ClusterData[]
    /** The metric a weight is a fraction of. */
    weightBasis?: string
    /** Absent for a clustering with no attributes; a file from before attributes reads the same. */
    attributeTitles?: Record<string, string>
}

export type ClusteringsData = Record<string, ClusteringData>

/** A plugin's lens with its node ids re-keyed to paths. Its content is checked only against the plugin's manifest. */
export interface PluginLensData {
    dataVersion: number
    nodes: Record<string, unknown>
    data?: unknown
}

/** By plugin id. */
export type PluginLensesData = Record<string, PluginLensData>

export interface CCFile {
    map: CodeMapNode
    settings: {
        fileSettings: FileSettings & {
            attributeTypes: AttributeTypes
            attributeDescriptors: AttributeDescriptors
            blacklist: Array<ImportedNodeRule>
            markedPackages: Array<MarkedPackage>
            domainWords: DomainLensData
            dependencyLevels: DependencyLevelData
            dependencyDeclarations: DependencyDeclarationData
            clusterings: ClusteringsData
            pluginLenses: PluginLensesData
        }
    }
    fileMeta: FileMeta
}

export interface FileCount {
    all?: number
    added: number
    removed: number
    changed: number
}

interface SquarifiedNode {
    name: string
    id?: number
    type: NodeType
    children?: CodeMapNode[]
    attributes?: KeyValuePair
    edgeAttributes?: {
        [key: string]: EdgeMetricCount
    }
    link?: string
    path?: string
    isExcluded?: boolean
    deltas?: {
        [key: string]: number
    }
    fixedPosition?: FixedPosition
    fileCount?: FileCount
}

interface StreetNode {
    value?: number
    rect?: Rectangle
    zOffset?: number
}
export interface CodeMapNode extends SquarifiedNode, StreetNode {}

export interface FixedPosition {
    left: number
    top: number
    width: number
    height: number
}

export enum NodeType {
    FILE = "File",
    FOLDER = "Folder"
}

export enum SortingOption {
    NAME = "Name",
    NUMBER_OF_FILES = "Number of Files",
    AREA_SIZE = "Area Size"
}

export interface Sorting {
    option: SortingOption
    orderAscending: boolean
}

export interface ColorLabelOptions {
    positive: boolean
    negative: boolean
    neutral: boolean
}

export const colorLabelTypes: readonly (keyof ColorLabelOptions)[] = ["positive", "neutral", "negative"] as const

export enum LabelMode {
    Height = "height",
    Color = "color"
}

export interface FileMeta {
    fileName: string
    fileChecksum: string
    apiVersion: string
    projectName: string
    exportedFileSize: number
    repoCreationDate?: string
}

export interface FileSettings {
    edges: Edge[]
}

export interface MetricsLensSource {
    attributeTypes: AttributeTypeMap
    attributeDescriptors: AttributeDescriptors
}

export interface DependencyLensSource {
    attributeTypes: AttributeTypeMap
}

/** A node's levelization depth in the dependency graph, keyed by node path. */
export type DependencyLevelData = Record<string, number>

export interface DependencyNamespace {
    parent?: string
    level: number
}

export interface DependencyLeaf {
    name: string
    kind: string
    namespace?: string
    level?: number
}

export interface DependencyLeafEdge {
    fromNodeName: string
    fromLeaf: string
    toNodeName: string
    toLeaf: string
    attributes: KeyValuePair
    usage: string[]
    isCyclic?: boolean
    isPointingUpwards?: boolean
}

/** The dependency graph as the code declares it: packages and declarations rather than folders and files. The
 * leaves are keyed by the path of their file, then by a key unique within it. Every table is optional, so an
 * empty object is a file without the layer. */
export interface DependencyDeclarationData {
    namespaces?: Record<string, DependencyNamespace>
    leaves?: Record<string, Record<string, DependencyLeaf>>
    leafEdges?: DependencyLeafEdge[]
}

export type DomainLensData = Record<string, DomainWord[]>

export interface DomainWord {
    text: string
    frequency: number
    tfidf?: number
}

export interface DomainLensSource {
    words: DomainLensData
}

export interface PrimaryMetrics {
    areaMetric: string
    heightMetric: string
    edgeMetric: string
    colorMetric: string
}

export interface MapColors {
    positive: string
    neutral: string
    negative: string
    selected: string
    positiveDelta: string
    negativeDelta: string
    base: string
    flat: string
    markingColors: string[]
    outgoingEdge: string
    incomingEdge: string
    labelColorAndAlpha: { rgb: string; alpha: number }
    /** Tracks whether positive/negative were swapped, so the Invert Colors
     * checkbox stays meaningful after individual colors are customized. */
    isColorRangeInverted?: boolean
    areDeltaColorsInverted?: boolean
}

export type HexMapColor = keyof Omit<MapColors, "labelColorAndAlpha" | "markingColors" | "isColorRangeInverted" | "areDeltaColorsInverted">

/** A null bound means it is to be reset. */
export interface ColorRange {
    from: number | null
    to: number | null
}

export type AttributeTypeMap = { [key: string]: AttributeTypeValue }

export interface AttributeTypes {
    nodes?: AttributeTypeMap
    edges?: AttributeTypeMap
}

export interface AttributeDescriptors {
    [key: string]: AttributeDescriptor
}

export interface AttributeDescriptor {
    title: string
    description: string
    hintLowValue: string
    hintHighValue: string
    link: string
    direction?: number
}

export enum AttributeTypeValue {
    absolute = "absolute",
    relative = "relative"
}

export enum ColorMode {
    trueGradient = "trueGradient",
    weightedGradient = "weightedGradient",
    focusedGradient = "focusedGradient",
    absolute = "absolute"
}

export interface Edge {
    fromNodeName: string
    toNodeName: string
    attributes: KeyValuePair
    visible?: EdgeVisibility
    isCyclic?: boolean
    isPointingUpwards?: boolean
}

export enum EdgeVisibility {
    none = "none",
    from = "from",
    to = "to",
    both = "both"
}

export interface EdgeMetricCount {
    incoming: number
    outgoing: number
}

export type EdgeMetricCountMap = Map<string, EdgeMetricCount>
export type NodeEdgeMetricsMap = Map<string, EdgeMetricCountMap>

/** A rule matching nodes by path, in gitignore syntax. The list it belongs to says what it does to the nodes it
 * matches, so it carries no type of its own. */
export interface NodeRule {
    path: string
    nodeType?: NodeType
}

/** A node the map leaves out entirely. */
export type ExcludedNode = NodeRule

/** A node the map draws short and grey, in the place it would otherwise occupy. */
export type FlattenedNode = NodeRule

/** A node rule as a loaded cc.json carried it. The file format calls the list a blacklist and types each entry, so
 * the type survives here; the app splits the entries into its own two lists on load. */
export interface ImportedNodeRule extends NodeRule {
    type: RuleEffect
}

/** What a rule does to the nodes it matches. Only metric rules still carry this: they live in one
 *  list because they are edited as one list. */
export type RuleEffect = "flatten" | "exclude"

export type MetricRuleOperator = "gt" | "gte" | "lt" | "lte" | "eq" | "between"

/** A flatten or exclude rule stated as a condition on a metric rather than a path. It stays a condition in state and
 * is re-evaluated on every render, so it keeps meaning the same thing when newer data is loaded. It addresses files
 * only — a folder's metrics are aggregates of its contents, which is a different question from the one it asks. */
export interface MetricRule {
    id: string
    metric: string
    operator: MetricRuleOperator
    value: number
    /** The inclusive upper bound, set only when the operator is `between`. */
    upperValue?: number
    type: RuleEffect
}

export interface MarkedPackage {
    path: string
    color: string
}

export interface EdgeMetricData {
    name: string
    maxValue: number
    minValue: number
    values: number[]
}

export interface NodeMetricData {
    name: string
    maxValue: number
    minValue: number
    values: number[]
}

export interface MetricData {
    nodeMetricData: NodeMetricData[]
    edgeMetricData: EdgeMetricData[]
}

export type RecursivePartial<T> = { [P in keyof T]?: RecursivePartial<T[P]> }

export interface KeyValuePair {
    [key: string]: number
}

export interface Node {
    name: string
    id: number
    width: number
    height: number
    length: number
    depth: number
    mapNodeDepth: number
    x0: number
    z0: number
    y0: number
    isLeaf: boolean
    deltas?: KeyValuePair
    attributes: KeyValuePair
    edgeAttributes: {
        [key: string]: EdgeMetricCount
    }
    heightDelta: number
    visible: boolean
    path: string
    link: string
    markingColor: string | void
    flat: boolean
    color: string
    incomingEdgePoint: Vector3
    outgoingEdgePoint: Vector3
}
