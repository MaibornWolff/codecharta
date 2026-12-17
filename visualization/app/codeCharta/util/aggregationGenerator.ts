import packageJson from "../../../package.json"
import { CCFile, CodeMapNode, NodeType } from "../model/codeCharta.model"
import { FileState } from "../model/files/files"
import { clone } from "./clone"
import { FileNameHelper } from "./fileNameHelper"
import { fileRoot } from "./fileRoot"
import { getUpdatedPath } from "./nodePathHelper"

export class AggregationGenerator {
    private static projectNameArray: string[] = []
    private static fileNameArray: string[] = []
    private static fileChecksumArray: string[] = []
    private static fileSizesSum = 0

    static calculateAggregationFile(fileStates: Pick<FileState, "file">[]) {
        const inputFiles = clone(fileStates.map(x => x.file))
        if (inputFiles.length === 1) {
            return inputFiles[0]
        }

        this.resetVariables()

        for (const inputFile of inputFiles) {
            this.projectNameArray.push(inputFile.fileMeta.projectName.replace(" ", "_"))
            this.fileNameArray.push(FileNameHelper.withoutCCExtension(inputFile.fileMeta.fileName).replace(" ", "_"))
            this.fileChecksumArray.push(inputFile.fileMeta.fileChecksum)
            this.fileSizesSum += inputFile.fileMeta.exportedFileSize
        }
        return this.getNewAggregatedMap(inputFiles)
    }

    private static getNewAggregatedMap(inputFiles: CCFile[]) {
        const outputFile: CCFile = {
            fileMeta: {
                projectName: `project_aggregation_of_${this.projectNameArray.join("_and_")}`,
                fileName: `file_aggregation_of_${this.fileNameArray.join("_and_")}`,
                fileChecksum: this.fileChecksumArray.join(";"),
                apiVersion: packageJson.codecharta.apiVersion,
                exportedFileSize: this.fileSizesSum
            },
            map: {
                name: fileRoot.rootName,
                type: NodeType.FOLDER,
                children: [],
                attributes: {},
                path: fileRoot.rootPath
            },
            settings: {
                fileSettings: {
                    edges: [],
                    blacklist: [],
                    attributeTypes: { nodes: {}, edges: {} },
                    attributeDescriptors: {},
                    markedPackages: [],
                    domainWords: {},
                    dependencyLevels: {},
                    dependencyDeclarations: {},
                    clusterings: {},
                    pluginLenses: {}
                }
            }
        }

        for (const inputMap of inputFiles) {
            outputFile.map.children.push(this.extractNodeFromMap(inputMap))
        }
        this.aggregateRootAttributes(outputFile)

        return outputFile
    }

    private static aggregateRootAttributes(outputFile: CCFile) {
        for (const { attributes } of outputFile.map.children) {
            for (const key of Object.keys(attributes)) {
                outputFile.map.attributes[key] ??= 0
                outputFile.map.attributes[key] += attributes[key]
            }
        }
    }

    private static extractNodeFromMap(inputMap: CCFile) {
        const outputNode: CodeMapNode = {
            name: inputMap.fileMeta.fileName,
            children: inputMap.map.children,
            type: inputMap.map.type
        }

        if (inputMap.map.path) {
            outputNode.path = getUpdatedPath(inputMap.fileMeta.fileName, inputMap.map.path)
        }

        for (const key of Object.keys(inputMap.map)) {
            if (key !== "name" && key !== "path" && key !== "children") {
                outputNode[key] = inputMap.map[key]
            }
        }
        this.updatePathOfAllChildren(inputMap.fileMeta.fileName, outputNode.children)
        return outputNode
    }

    private static updatePathOfAllChildren(fileName: string, children: CodeMapNode[]) {
        for (const child of children) {
            if (child.path) {
                child.path = getUpdatedPath(fileName, child.path)
            }

            if (child.children) {
                this.updatePathOfAllChildren(fileName, child.children)
            }
        }
    }

    private static resetVariables() {
        this.projectNameArray = []
        this.fileNameArray = []
        this.fileChecksumArray = []
        this.fileSizesSum = 0
    }
}
