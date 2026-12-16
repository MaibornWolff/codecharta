package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SwiftModulesTest {
    private fun segments(slashed: String) = slashed.split("/")

    @Test
    fun `should give a file the target whose folder holds it, the deepest of several`() {
        // Arrange
        val manifest = """.target(name: "Cellar", path: "Sources"), .target(name: "CellarModel", path: "Sources/Model")"""
        val modules = SwiftModules.of(mapOf(emptyList<String>() to manifest), emptySet(), "app")

        // Act
        val moduleNames = listOf("Sources/Creature.swift", "Sources/Model/Speed.swift").map { modules.moduleOf(segments(it)) }

        // Assert
        assertThat(moduleNames).containsExactly("Cellar", "CellarModel")
    }

    @Test
    fun `should find a target in the first default folder that exists below its package`() {
        // Arrange
        val manifest = """.target(name: "Cellar"), .testTarget(name: "CellarTests")"""
        val folders = setOf(segments("pkg/Source/Cellar"), segments("pkg/Tests/CellarTests"))
        val modules = SwiftModules.of(mapOf(listOf("pkg") to manifest), folders, "app")

        // Act
        val moduleNames = listOf("pkg/Source/Cellar/Creature.swift", "pkg/Tests/CellarTests/CreatureTests.swift").map {
            modules.moduleOf(segments(it))
        }

        // Assert
        assertThat(moduleNames).containsExactly("Cellar", "CellarTests")
    }

    @Test
    fun `should give a file no target holds the module named after the analysis root`() {
        // Arrange
        val modules = SwiftModules.of(emptyMap(), emptySet(), "cellar-and-centaurs")

        // Act
        val module = modules.moduleOf(segments("Model/Creature.swift"))

        // Assert
        assertThat(module).isEqualTo("cellar_and_centaurs")
        assertThat(modules.names).containsExactly("cellar_and_centaurs")
    }

    @Test
    fun `should give a file below a Tests folder no target holds a test module that sees the module of the analysis root`() {
        // Arrange
        val modules = SwiftModules.of(emptyMap(), emptySet(), "cellar")

        // Act
        val appModule = modules.moduleOf(segments("Sources/Tavern.swift"))
        val testModule = modules.moduleOf(segments("Tests/Unit/TavernTests.swift"))

        // Assert
        assertThat(testModule).isEqualTo("cellarTests")
        assertThat(modules.implicitImportOf(testModule)).isEqualTo("cellar")
        assertThat(modules.implicitImportOf(appModule)).isNull()
    }

    @Test
    fun `should keep a file below a Tests folder in the target whose folder holds it`() {
        // Arrange
        val modules = SwiftModules.of(mapOf(emptyList<String>() to """.target(name: "Cellar", path: "Sources")"""), emptySet(), "app")

        // Act
        val module = modules.moduleOf(segments("Sources/Tests/Fixture.swift"))

        // Assert
        assertThat(module).isEqualTo("Cellar")
        assertThat(modules.implicitImportOf(module)).isNull()
    }

    @Test
    fun `should write a target name as an identifier the code can import`() {
        // Arrange
        val targetNames = listOf("swift-log", "Cellar.Core", "2D", "Cellar")

        // Act
        val moduleNames = targetNames.map { SwiftModules.moduleNameOf(it) }

        // Assert
        assertThat(moduleNames).containsExactly("swift_log", "Cellar_Core", "_2D", "Cellar")
    }
}
