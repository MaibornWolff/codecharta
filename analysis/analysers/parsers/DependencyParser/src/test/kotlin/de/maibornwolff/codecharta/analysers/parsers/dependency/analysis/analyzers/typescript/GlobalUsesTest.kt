package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.typescript

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.TSE_GLOBAL_SEGMENT
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileInfo
import de.maibornwolff.codecharta.analysers.parsers.dependency.input.SupportedLanguage
import de.maibornwolff.treesitter.excavationsite.api.UsedType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GlobalUsesTest {
    @TempDir
    lateinit var analysisRoot: File

    private fun globalUse(name: String) = UsedType(name = name, namespacePrefix = listOf(TSE_GLOBAL_SEGMENT))

    private fun fileInfo() = FileInfo(SupportedLanguage.TYPESCRIPT, "app.ts", "", analysisRoot)

    @Test
    fun `should write a use of a global name as each global of that name`() {
        // Arrange
        File(analysisRoot, "a.d.ts").writeText("interface Registry { a: number }")
        File(analysisRoot, "b.d.ts").writeText("interface Registry { b: number }")

        // Act
        val written = GlobalUses.of(setOf(globalUse("Registry"), UsedType("Model")), fileInfo())

        // Assert
        assertThat(written.map { it.name }).containsExactlyInAnyOrder("a_d.Registry", "b_d.Registry", "Model")
    }

    @Test
    fun `should keep a free upper-case name that no global declares as written and drop a lower-case one`() {
        // Arrange
        val uses = setOf(globalUse("Shape"), globalUse("console"))

        // Act
        val written = GlobalUses.of(uses, fileInfo())

        // Assert
        assertThat(written.map { it.name to it.namespacePrefix }).containsExactly("Shape" to emptyList<String>())
    }

    @Test
    fun `should write a member of a global namespace as that member and drop one the namespace does not declare`() {
        // Arrange
        File(analysisRoot, "intl.d.ts").writeText("export {}\ndeclare global { namespace Intl { class DurationFormat {} } }")
        val uses = setOf(globalUse("Intl.DurationFormat"), globalUse("Intl.Collator"))

        // Act
        val written = GlobalUses.of(uses, fileInfo())

        // Assert
        assertThat(written.map { it.name to it.namespacePrefix }).containsExactly("intl_d.Intl.DurationFormat" to emptyList<String>())
    }
}
