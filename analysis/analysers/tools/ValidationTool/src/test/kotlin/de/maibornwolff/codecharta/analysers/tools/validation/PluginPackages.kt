package de.maibornwolff.codecharta.analysers.tools.validation

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal const val REPORT_MANIFEST = """{
    "id": "report",
    "name": "Report",
    "version": "1.4.0",
    "apiVersion": 1,
    "lens": {
        "dataVersion": 1,
        "nodeSchema": { "type": "object", "properties": { "isTest": { "type": "boolean" } }, "additionalProperties": false },
        "dataSchema": { "type": "object", "properties": { "commits": { "type": "array" } }, "additionalProperties": false }
    }
}"""

internal fun writePluginPackage(directory: File, manifest: String, manifestEntry: String = "plugin.json"): File {
    val pluginFile = File(directory, "plugin-${System.nanoTime()}.ccplugin")
    ZipOutputStream(pluginFile.outputStream()).use { zip ->
        zip.putNextEntry(ZipEntry(manifestEntry))
        zip.write(manifest.toByteArray())
        zip.closeEntry()
        zip.putNextEntry(ZipEntry("index.js"))
        zip.write("export default {}".toByteArray())
        zip.closeEntry()
    }
    return pluginFile
}
