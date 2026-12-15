package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.DeclaringCopy
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FilePath
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SwiftCopyRulesTest {
    private fun file(slashed: String) = FilePath(slashed.split("/"))

    private fun part(slashed: String) = DeclaringCopy(file(slashed), true, SwiftAnalyzer.PART_KIND)

    @Test
    fun `should point at the declaration, not at an implementation part in the using file`() {
        // Arrange
        val copies = listOf(DeclaringCopy(file("Sources/Model/Creature.swift"), false), part("Sources/App/Creature+View.swift"))

        // Act
        val files = swiftCopyRules.filesFor(copies, file("Sources/App/Creature+View.swift"))

        // Assert
        assertThat(files).containsExactly(file("Sources/Model/Creature.swift"))
    }

    @Test
    fun `should point at the private declaration of the using file before one of another file`() {
        // Arrange
        val copies = listOf(DeclaringCopy(file("Sources/Helper.swift"), false), DeclaringCopy(file("Sources/Creature.swift"), true))

        // Act
        val files = swiftCopyRules.filesFor(copies, file("Sources/Creature.swift"))

        // Assert
        assertThat(files).containsExactly(file("Sources/Creature.swift"))
    }

    @Test
    fun `should point at an implementation part where no declaration of its path is`() {
        // Arrange
        val copies = listOf(part("Sources/App/Creature+View.swift"))

        // Act
        val files = swiftCopyRules.filesFor(copies, file("Sources/App/Banner.swift"))

        // Assert
        assertThat(files).containsExactly(file("Sources/App/Creature+View.swift"))
    }

    @Test
    fun `should point at the nearest of several declarations in other files`() {
        // Arrange
        val copies =
            listOf(DeclaringCopy(file("Sources/Server/Platform.swift"), false), DeclaringCopy(file("Sources/App/Platform.swift"), false))

        // Act
        val files = swiftCopyRules.filesFor(copies, file("Sources/App/Banner.swift"))

        // Assert
        assertThat(files).containsExactly(file("Sources/App/Platform.swift"))
    }
}
