package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileInfo
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.NodeType
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.TypeOfUsage
import de.maibornwolff.codecharta.analysers.parsers.dependency.input.SupportedLanguage
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SwiftAnalyzerTest {
    private fun analyze(path: String, code: String) = SwiftAnalyzer(FileInfo(SupportedLanguage.SWIFT, path, code.trimIndent())).analyze()

    @Test
    fun `should give a file analysed on its own a leaf per declaration in the module of its folder`() {
        // Arrange
        val code = """
            struct Creature { enum Kind {} }
            protocol Fightable {}
            func rollD20() -> Int { 20 }
            let sides = 20
            print(sides)
        """

        // Act
        val report = analyze("Cellar/Creature.swift", code)

        // Assert
        assertThat(report.nodes.map { it.pathWithName.withDots() to it.nodeType }).containsExactly(
            "Cellar.Creature" to NodeType.CLASS,
            "Cellar.Creature.Kind" to NodeType.ENUM,
            "Cellar.Fightable" to NodeType.INTERFACE,
            "Cellar.rollD20" to NodeType.FUNCTION,
            "Cellar.sides" to NodeType.VARIABLE,
            "Cellar.Creature_script" to NodeType.SCRIPT
        )
    }

    @Test
    fun `should make a conformance to a protocol an implementation and a superclass an inheritance`() {
        // Arrange
        val code = """
            protocol Fightable {}
            protocol Wanderer: Fightable {}
            class Creature {}
            final class Centaur: Creature, Wanderer {}
        """

        // Act
        val report = analyze("Cellar/Centaur.swift", code)

        // Assert
        val usages = report.nodes.associate { node -> node.pathWithName.withDots() to node.usedTypes.map { it.name to it.usageSource } }
        assertThat(usages["Cellar.Wanderer"]).containsExactly("Cellar.Fightable" to TypeOfUsage.INHERITANCE)
        assertThat(usages["Cellar.Centaur"]).containsExactlyInAnyOrder(
            "Cellar.Creature" to TypeOfUsage.INHERITANCE,
            "Cellar.Wanderer" to TypeOfUsage.IMPLEMENTATION
        )
    }

    @Test
    fun `should make the extensions in the type's own file and the branches of an if directive one leaf`() {
        // Arrange
        val code = """
            struct Speed {}
            struct Lair {}
            #if os(iOS)
            struct Creature { let speed: Speed }
            #else
            struct Creature {}
            #endif
            extension Creature { func rest(in lair: Lair) {} }
        """

        // Act
        val report = analyze("Cellar/Creature.swift", code)

        // Assert
        val creature = report.nodes.single { it.pathWithName.withDots() == "Cellar.Creature" }
        assertThat(creature.usedTypes.map { it.name }).containsExactlyInAnyOrder("Cellar.Speed", "Cellar.Lair")
        assertThat(creature.isImplementationPart).isFalse()
    }

    @Test
    fun `should declare nothing in a manifest`() {
        // Arrange
        val code = """
            import PackageDescription
            let package = Package(name: "Cellar")
        """

        // Act
        val report = analyze("Package.swift", code)

        // Assert
        assertThat(report.nodes).isEmpty()
    }
}
