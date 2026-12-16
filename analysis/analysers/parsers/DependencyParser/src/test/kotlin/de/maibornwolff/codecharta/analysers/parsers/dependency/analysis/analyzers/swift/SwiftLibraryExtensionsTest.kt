package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclaration
import de.maibornwolff.treesitter.excavationsite.api.SwiftDeclarationKind
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SwiftLibraryExtensionsTest {
    private fun extensionOf(type: String, vararg members: String, isFilePrivate: Boolean = false) = SwiftDeclaration(
        name = type,
        kind = SwiftDeclarationKind.EXTENSION,
        uses = emptyList(),
        isFilePrivate = isFilePrivate,
        extendedType = listOf(type),
        members = members.toSet()
    )

    @Test
    fun `should give every extension of a library type the path of the type in its module, in its own file`() {
        // Arrange
        val extensions = SwiftLibraryExtensions()

        // Act
        val first = extensions.add(listOf("Shout.swift"), "Cellar", extensionOf("String", "shouted"))
        val second = extensions.add(listOf("Whisper.swift"), "Cellar", extensionOf("String", "whispered"))

        // Assert
        assertThat(listOf(first, second).map { it.file to it.path }).containsExactly(
            listOf("Shout.swift") to listOf("Cellar", "String"),
            listOf("Whisper.swift") to listOf("Cellar", "String")
        )
        assertThat(extensions.typeNamed("Cellar", "String")?.kind).isEqualTo(SwiftDeclarationKind.EXTENSION)
    }

    @Test
    fun `should find each extension of a module that adds a member, of whichever library type`() {
        // Arrange
        val extensions = SwiftLibraryExtensions()
        extensions.add(listOf("Shout.swift"), "Cellar", extensionOf("String", "shouted"))
        extensions.add(listOf("Shout+Substring.swift"), "Cellar", extensionOf("Substring", "shouted"))
        extensions.add(listOf("Whisper.swift"), "Cellar", extensionOf("String", "whispered"))
        extensions.add(listOf("Lore/Shout.swift"), "Lore", extensionOf("String", "shouted"))

        // Act
        val adding = extensions.addingMember("Cellar", "shouted", listOf("Tavern.swift"))

        // Assert
        assertThat(adding.map { it.file to it.path.last() }).containsExactly(
            listOf("Shout.swift") to "String",
            listOf("Shout+Substring.swift") to "Substring"
        )
    }

    @Test
    fun `should find the member of a private extension from its own file only`() {
        // Arrange
        val extensions = SwiftLibraryExtensions()
        extensions.add(listOf("Secret.swift"), "Cellar", extensionOf("String", "muttered", isFilePrivate = true))

        // Act
        val fromOwnFile = extensions.addingMember("Cellar", "muttered", listOf("Secret.swift"))
        val fromOtherFile = extensions.addingMember("Cellar", "muttered", listOf("Tavern.swift"))

        // Assert
        assertThat(fromOwnFile.map { it.file }).containsExactly(listOf("Secret.swift"))
        assertThat(fromOtherFile).isEmpty()
    }
}
