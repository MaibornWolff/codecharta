import { ValidateFunction } from "ajv"
import { PluginLensData } from "../../../model/codeCharta.model"
import { PluginLens } from "../model/pluginApi"
import { PluginManifest } from "../model/pluginManifest"
import { createSchemaValidator, describeSchemaErrors } from "./pluginManifest"

const MAX_LISTED_NODE_PROBLEMS = 5

export interface PluginLensValidation {
    lens: PluginLens | null
    problems: string[]
}

export type PluginLensValidator = (lens: PluginLensData | undefined) => PluginLensValidation

const NO_LENS: PluginLensValidation = { lens: null, problems: [] }

export function createPluginLensValidator(manifest: PluginManifest): PluginLensValidator {
    const declaration = manifest.lens
    const validator = createSchemaValidator()
    const validateNode = declaration?.nodeSchema ? validator.compile(declaration.nodeSchema) : null
    const validateData = declaration?.dataSchema ? validator.compile(declaration.dataSchema) : null

    return lens => {
        if (lens === undefined) {
            return NO_LENS
        }
        if (declaration === undefined) {
            return { lens: null, problems: [`${manifest.name} declares no lens`] }
        }
        if (lens.dataVersion !== declaration.dataVersion) {
            const reader = `${manifest.name} ${manifest.version}`
            return {
                lens: null,
                problems: [`its data version is ${lens.dataVersion}, but ${reader} reads data version ${declaration.dataVersion}`]
            }
        }
        const problems = [...nodeProblems(lens, validateNode, manifest.name), ...dataProblems(lens, validateData, manifest.name)]
        return problems.length === 0 ? { lens, problems } : { lens: null, problems }
    }
}

function nodeProblems(lens: PluginLensData, validateNode: ValidateFunction | null, pluginName: string): string[] {
    const entries = Object.entries(lens.nodes)
    if (validateNode === null) {
        return entries.length === 0 ? [] : [`it carries node entries, which ${pluginName} does not declare`]
    }
    const problems: string[] = []
    for (const [path, entry] of entries) {
        if (!validateNode(entry)) {
            problems.push(`${path}: ${describeSchemaErrors(validateNode.errors)}`)
        }
    }
    return problems.length <= MAX_LISTED_NODE_PROBLEMS
        ? problems
        : [...problems.slice(0, MAX_LISTED_NODE_PROBLEMS), `and ${problems.length - MAX_LISTED_NODE_PROBLEMS} more node entries`]
}

function dataProblems(lens: PluginLensData, validateData: ValidateFunction | null, pluginName: string): string[] {
    if (lens.data === undefined) {
        return []
    }
    if (validateData === null) {
        return [`it carries data, which ${pluginName} does not declare`]
    }
    return validateData(lens.data) ? [] : [`data: ${describeSchemaErrors(validateData.errors)}`]
}
