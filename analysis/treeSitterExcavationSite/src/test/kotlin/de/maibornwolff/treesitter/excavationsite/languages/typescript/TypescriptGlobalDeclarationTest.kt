package de.maibornwolff.treesitter.excavationsite.languages.typescript

import de.maibornwolff.treesitter.excavationsite.api.Language
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterDependencies
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class TypescriptGlobalDeclarationTest {
    private fun scopesOf(code: String): List<Pair<String, List<String>>> =
        TreeSitterDependencies.analyze(code, Language.TYPESCRIPT).declarations.filter { it.name.isNotEmpty() }.map {
            it.name to
                it.parentPath
        }

    @Test
    fun `should mark every top-level declaration of a script file global`() {
        // Arrange
        val code = """
            interface Registry { size: number }
            declare const VERSION: string
            function helper(): number { return 1 }
        """.trimIndent()

        // Act
        val scopes = scopesOf(code)

        // Assert
        assertThat(scopes).containsExactlyInAnyOrder(
            "Registry" to listOf("GLOBAL"),
            "VERSION" to listOf("GLOBAL"),
            "helper" to listOf("GLOBAL")
        )
    }

    @Test
    fun `should extract the declarations of a declare global block of a module as global ones`() {
        // Arrange
        val code = """
            export class Shell {}
            declare global {
              interface Settings { debug: boolean }
              const BUILD: string
            }
        """.trimIndent()

        // Act
        val scopes = scopesOf(code)

        // Assert
        assertThat(scopes).containsExactlyInAnyOrder(
            "Shell" to emptyList(),
            "Settings" to listOf("GLOBAL"),
            "BUILD" to listOf("GLOBAL")
        )
    }

    @Test
    fun `should mark a name no module binding binds as a possible global, not an imported or an own one`() {
        // Arrange
        val code = """
            import { Model } from './model'
            const VERSION = '1'
            export function info(registry: Registry, model: Model): string {
              return VERSION + legacyHelper()
            }
        """.trimIndent()

        // Act
        val uses = TreeSitterDependencies
            .analyze(code, Language.TYPESCRIPT)
            .declarations
            .single { it.name == "info" }
            .usedTypes
            .map { it.name to it.namespacePrefix }

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(
            "Registry" to listOf("GLOBAL"),
            "legacyHelper" to listOf("GLOBAL"),
            "Model" to emptyList(),
            "VERSION" to emptyList()
        )
    }

    @Test
    fun `should extract every member of a namespace in a declare global block as a global member, exported or not`() {
        // Arrange
        val code = """
            export {}
            declare global {
              namespace Intl {
                class DurationFormat {}
                function supportedValuesOf(key: string): string[]
                namespace Calendars { const gregorian: string }
              }
            }
        """.trimIndent()

        // Act
        val scopes = scopesOf(code)

        // Assert
        assertThat(scopes).containsExactlyInAnyOrder(
            "Intl" to listOf("GLOBAL"),
            "DurationFormat" to listOf("GLOBAL", "Intl"),
            "supportedValuesOf" to listOf("GLOBAL", "Intl"),
            "Calendars" to listOf("GLOBAL", "Intl"),
            "gregorian" to listOf("GLOBAL", "Intl", "Calendars")
        )
    }

    @Test
    fun `should place the members of a declared namespace of a script file in the global scope`() {
        // Arrange
        val code = """
            declare namespace Tavern { class Keg {} }
            namespace Cellar {
              export class Barrel {}
              class Cask {}
            }
        """.trimIndent()

        // Act
        val scopes = scopesOf(code)

        // Assert
        assertThat(scopes).containsExactlyInAnyOrder(
            "Tavern" to listOf("GLOBAL"),
            "Keg" to listOf("GLOBAL", "Tavern"),
            "Cellar" to listOf("GLOBAL"),
            "Barrel" to listOf("GLOBAL", "Cellar")
        )
    }

    @Test
    fun `should keep the member chain of a name no module binding binds as one global use`() {
        // Arrange
        val code = """
            import { Color } from './color'
            export function render(): string {
              const collator = new Intl.Collator()
              const locales = Intl.NumberFormat.supportedLocalesOf(['en'])
              return collator.compare('a', 'b') + locales.length + Color.Red + window.name
            }
        """.trimIndent()

        // Act
        val uses = TreeSitterDependencies
            .analyze(code, Language.TYPESCRIPT)
            .declarations
            .single { it.name == "render" }
            .usedTypes
            .map { it.name to it.namespacePrefix }

        // Assert
        assertThat(uses).containsExactlyInAnyOrder(
            "Intl.Collator" to listOf("GLOBAL"),
            "Intl.NumberFormat.supportedLocalesOf" to listOf("GLOBAL"),
            "window.name" to listOf("GLOBAL"),
            "Color" to emptyList()
        )
    }
}
