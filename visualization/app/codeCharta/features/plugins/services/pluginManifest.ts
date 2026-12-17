import Ajv, { ErrorObject } from "ajv"
import { PluginManifest, SUPPORTED_PLUGIN_API_VERSION } from "../model/pluginManifest"

const PLUGIN_ID_PATTERN = "^[a-z][a-z0-9-]{0,63}$"

/** Unknown top-level keys pass, so a newer manifest still reads; the lens it brings is checked strictly. */
const MANIFEST_SCHEMA = {
    type: "object",
    required: ["id", "name", "version", "apiVersion"],
    properties: {
        id: { type: "string", pattern: PLUGIN_ID_PATTERN },
        name: { type: "string", minLength: 1 },
        version: { type: "string", minLength: 1 },
        apiVersion: { type: "integer", minimum: 1 },
        description: { type: "string" },
        lens: {
            type: "object",
            required: ["dataVersion"],
            additionalProperties: false,
            properties: {
                dataVersion: { type: "integer", minimum: 1 },
                nodeSchema: { type: "object" },
                dataSchema: { type: "object" }
            }
        }
    }
}

const LENS_SCHEMA_KEYS = ["nodeSchema", "dataSchema"] as const

export function createSchemaValidator() {
    return new Ajv({ allErrors: true, strict: false })
}

export function describeSchemaErrors(errors: ErrorObject[] | null | undefined): string {
    return (errors ?? []).map(error => `${error.instancePath || "/"} ${error.message}`).join("; ")
}

export function parsePluginManifest(content: unknown): PluginManifest {
    const validator = createSchemaValidator()
    if (!validator.validate(MANIFEST_SCHEMA, content)) {
        throw new Error(`plugin.json is invalid: ${describeSchemaErrors(validator.errors)}`)
    }
    const manifest = content as PluginManifest
    if (manifest.apiVersion !== SUPPORTED_PLUGIN_API_VERSION) {
        throw new Error(
            `${manifest.name} is written for plugin API ${manifest.apiVersion}, but this CodeCharta supports plugin API ${SUPPORTED_PLUGIN_API_VERSION}.`
        )
    }
    checkLensSchemas(manifest, validator)
    return manifest
}

function checkLensSchemas(manifest: PluginManifest, validator: Ajv) {
    for (const key of LENS_SCHEMA_KEYS) {
        const schema = manifest.lens?.[key]
        if (schema !== undefined && !validator.validateSchema(schema)) {
            throw new Error(`The lens's ${key} of ${manifest.name} is no valid JSON Schema: ${describeSchemaErrors(validator.errors)}`)
        }
    }
}
