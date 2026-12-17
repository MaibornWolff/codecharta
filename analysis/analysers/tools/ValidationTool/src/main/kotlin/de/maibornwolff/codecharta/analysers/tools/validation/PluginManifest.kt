package de.maibornwolff.codecharta.analysers.tools.validation

import org.everit.json.schema.Schema

class PluginManifest(val id: String, val version: String, val lens: DeclaredPluginLens?)

class DeclaredPluginLens(val dataVersion: Int, val nodeSchema: Schema?, val dataSchema: Schema?)

class InvalidPluginException(message: String) : RuntimeException(message)
