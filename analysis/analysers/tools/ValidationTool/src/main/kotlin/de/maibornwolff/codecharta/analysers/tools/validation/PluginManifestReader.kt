package de.maibornwolff.codecharta.analysers.tools.validation

import org.everit.json.schema.Schema
import org.everit.json.schema.SchemaException
import org.everit.json.schema.ValidationException
import org.everit.json.schema.loader.SchemaClient
import org.everit.json.schema.loader.SchemaLoader
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile

object PluginManifestReader {
    private const val MANIFEST_ENTRY = "plugin.json"
    private const val MANIFEST_SCHEMA_PATH = "plugin-manifest.json"
    private const val LENS_KEY = "lens"
    private const val NODE_SCHEMA_KEY = "nodeSchema"
    private const val DATA_SCHEMA_KEY = "dataSchema"

    private val manifestSchema: Schema by lazy {
        val schemaJson = JSONObject(JSONTokener(javaClass.classLoader.getResourceAsStream(MANIFEST_SCHEMA_PATH)))
        SchemaLoader.load(schemaJson)
    }

    fun read(pluginFile: File): PluginManifest {
        val manifest = readManifestJson(pluginFile)
        try {
            manifestSchema.validate(manifest)
        } catch (e: ValidationException) {
            throw InvalidPluginException("${pluginFile.name}: $MANIFEST_ENTRY is no valid manifest: ${e.allMessages.joinToString("; ")}")
        }
        val lens = manifest.optJSONObject(LENS_KEY)?.let { readDeclaredLens(it, pluginFile.name) }
        return PluginManifest(manifest.getString("id"), manifest.getString("version"), lens)
    }

    private fun readManifestJson(pluginFile: File): JSONObject = try {
        ZipFile(pluginFile).use { zip ->
            val entry =
                zip.getEntry(MANIFEST_ENTRY) ?: throw InvalidPluginException("${pluginFile.name} has no $MANIFEST_ENTRY at its root.")
            zip.getInputStream(entry).use { JSONObject(JSONTokener(it)) }
        }
    } catch (e: IOException) {
        throw InvalidPluginException("${pluginFile.name} is no plugin package: ${e.message}")
    } catch (e: JSONException) {
        throw InvalidPluginException("${pluginFile.name}: $MANIFEST_ENTRY is no valid JSON: ${e.message}")
    }

    private fun readDeclaredLens(lens: JSONObject, pluginFileName: String): DeclaredPluginLens = DeclaredPluginLens(
        dataVersion = lens.getInt("dataVersion"),
        nodeSchema = loadLensSchema(lens, NODE_SCHEMA_KEY, pluginFileName),
        dataSchema = loadLensSchema(lens, DATA_SCHEMA_KEY, pluginFileName)
    )

    private fun loadLensSchema(lens: JSONObject, schemaKey: String, pluginFileName: String): Schema? {
        if (!lens.has(schemaKey)) return null
        val location = "$pluginFileName: $LENS_KEY.$schemaKey"
        return try {
            SchemaLoader
                .builder()
                .draftV7Support()
                .schemaClient(refusingRemoteReferences(location))
                .schemaJson(lens.get(schemaKey))
                .build()
                .load()
                .build()
        } catch (e: SchemaException) {
            throw InvalidPluginException("$location is no valid JSON Schema: ${e.message}")
        }
    }

    // A check must not fetch from the network, so a plugin's schemas have to be self-contained.
    private fun refusingRemoteReferences(location: String) = SchemaClient { url ->
        throw InvalidPluginException("$location refers to $url; a plugin's schemas must be self-contained.")
    }
}
