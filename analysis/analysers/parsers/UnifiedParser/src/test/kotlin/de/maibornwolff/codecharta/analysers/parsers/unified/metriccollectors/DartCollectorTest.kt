package de.maibornwolff.codecharta.analysers.parsers.unified.metriccollectors

import de.maibornwolff.treesitter.excavationsite.api.AvailableFileMetrics
import de.maibornwolff.treesitter.excavationsite.api.Language
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.io.File

class DartCollectorTest {
    private val collector = TreeSitterLibraryCollector(Language.DART)

    private fun createTestFile(content: String): File {
        val tempFile = File.createTempFile("testFile", ".dart")
        tempFile.writeText(content)
        tempFile.deleteOnExit()
        return tempFile
    }

    @Test
    fun `should collect complexity and functions of a Dart class`() {
        // Arrange
        val input = createTestFile(
            """
            class Creature {
              int heal(int amount) {
                if (amount > 0 && alive) {
                  return amount;
                }
                return 0;
              }
            }
            """.trimIndent()
        )

        // Act
        val result = collector.collectMetricsForFile(input)

        // Assert
        assertThat(result.attributes[AvailableFileMetrics.COMPLEXITY.metricName]).isEqualTo(3.0)
        assertThat(result.attributes[AvailableFileMetrics.NUMBER_OF_FUNCTIONS.metricName]).isEqualTo(1.0)
    }

    @Test
    fun `should be the collector of dart files`() {
        // Arrange
        val extension = "dart"

        // Act
        val collectorOfExtension = AvailableCollectors.forExtension(extension)

        // Assert
        assertThat(collectorOfExtension).isEqualTo(AvailableCollectors.DART)
    }
}
