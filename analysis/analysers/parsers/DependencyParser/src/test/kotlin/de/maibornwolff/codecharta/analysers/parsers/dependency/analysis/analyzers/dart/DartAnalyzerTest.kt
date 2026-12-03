package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileInfo
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.NodeType
import de.maibornwolff.codecharta.analysers.parsers.dependency.input.SupportedLanguage
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DartAnalyzerTest {
    @Test
    fun `should give a file analysed on its own a leaf per declaration at its file path`() {
        // Arrange
        val code = """
            class Creature {}
            enum SpeedType { walking }
            int rollD20() => 20;
            const maxHitPoints = 100;
        """.trimIndent()

        // Act
        val report = DartAnalyzer(FileInfo(SupportedLanguage.DART, "lib/model/creature.g.dart", code)).analyze()

        // Assert
        assertThat(report.nodes.map { it.pathWithName.withDots() to it.nodeType }).containsExactly(
            "lib.model.creature_g.Creature" to NodeType.CLASS,
            "lib.model.creature_g.SpeedType" to NodeType.ENUM,
            "lib.model.creature_g.rollD20" to NodeType.FUNCTION,
            "lib.model.creature_g.maxHitPoints" to NodeType.VARIABLE
        )
    }

    @Test
    fun `should make an abstract interface class an interface and an extension type a value class`() {
        // Arrange
        val code = """
            abstract interface class Fightable {}
            extension type CreatureId(String value) {}
            mixin Galloping {}
        """.trimIndent()

        // Act
        val report = DartAnalyzer(FileInfo(SupportedLanguage.DART, "lib/creature.dart", code)).analyze()

        // Assert
        assertThat(report.nodes.map { it.pathWithName.withDots() to it.nodeType }).containsExactly(
            "lib.creature.Fightable" to NodeType.INTERFACE,
            "lib.creature.CreatureId" to NodeType.VALUECLASS,
            "lib.creature.Galloping" to NodeType.CLASS
        )
    }

    @Test
    fun `should make a getter and a setter of one name one leaf with the uses of both`() {
        // Arrange
        val code = """
            class Speed {}
            class Lair {}
            Speed get pace => Speed();
            set pace(Lair lair) {}
        """.trimIndent()

        // Act
        val report = DartAnalyzer(FileInfo(SupportedLanguage.DART, "lib/pace.dart", code)).analyze()

        // Assert
        val pace = report.nodes.single { it.pathWithName.parts.last() == "pace" }
        assertThat(pace.usedTypes.map { it.name }).containsExactlyInAnyOrder("lib.pace.Speed", "lib.pace.Lair")
    }
}
