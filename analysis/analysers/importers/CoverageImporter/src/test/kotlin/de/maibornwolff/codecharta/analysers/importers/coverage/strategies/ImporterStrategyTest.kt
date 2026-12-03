package de.maibornwolff.codecharta.analysers.importers.coverage.strategies

import de.maibornwolff.codecharta.model.ProjectBuilder
import de.maibornwolff.codecharta.progresstracker.ParsingUnit
import de.maibornwolff.codecharta.progresstracker.ProgressTracker
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.xml.sax.SAXParseException
import java.io.File
import java.io.PrintStream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ImporterStrategyTest {
    private val testStrategy = object : ImporterStrategy {
        override val progressTracker: ProgressTracker = ProgressTracker()
        override var totalTrackingItems: Long = 0
        override val parsingUnit: ParsingUnit = ParsingUnit.Lines

        override fun addNodesToProjectBuilder(
            coverageFile: File,
            projectBuilder: ProjectBuilder,
            error: PrintStream,
            keepFullPaths: Boolean
        ) {
            // Implementation not needed for this test
        }
    }

    @Test
    fun `should calculate coverage percentages accurately`() {
        assertEquals(100.0, testStrategy.calculatePercentage(0, 0))
        assertEquals(0.0, testStrategy.calculatePercentage(0, 10))
        assertEquals(33.33, testStrategy.calculatePercentage(1, 3))
        assertEquals(50.0, testStrategy.calculatePercentage(1, 2))
        assertEquals(66.67, testStrategy.calculatePercentage(2, 3))
        assertEquals(85.0, testStrategy.calculatePercentage(17, 20))
        assertEquals(100.0, testStrategy.calculatePercentage(3, 3))
    }

    @Test
    fun `should throw if values are invalid percentages`() {
        val exception = assertThrows<IllegalArgumentException> { testStrategy.calculatePercentage(1, 0) }
        assertThat(exception.message).isEqualTo("Denominator must be greater than or equal to numerator")
        val exception1 = assertThrows<IllegalArgumentException> { testStrategy.calculatePercentage(1, -1) }
        assertThat(exception1.message).isEqualTo("Denominator must be greater than or equal to 0")
        val exception2 = assertThrows<IllegalArgumentException> { testStrategy.calculatePercentage(-1, 1) }
        assertThat(exception2.message).isEqualTo("Numerator must be greater than or equal to 0")
    }

    @Test
    fun `should not resolve an external general entity when parsing a report`(
        @TempDir directory: File
    ) {
        // Arrange
        val secretFile = File(directory, "secret.txt").apply { writeText(SECRET) }
        val report = File(directory, "report.xml").apply {
            writeText(
                """<?xml version="1.0"?>
                |<!DOCTYPE report [<!ENTITY leak SYSTEM "${secretFile.toURI()}">]>
                |<report>&leak;</report>
                """.trimMargin()
            )
        }

        // Act
        val document = testStrategy.parseXML(report.absolutePath)

        // Assert
        assertThat(document.documentElement.textContent).doesNotContain(SECRET)
    }

    @Test
    fun `should not load an external parameter entity when parsing a report`(
        @TempDir directory: File
    ) {
        // Arrange
        val declarations = File(directory, "declarations.dtd").apply { writeText("<!ENTITY leak \"$SECRET\">") }
        val report = File(directory, "report.xml").apply {
            writeText(
                """<?xml version="1.0"?>
                |<!DOCTYPE report [<!ENTITY % declarations SYSTEM "${declarations.toURI()}"> %declarations;]>
                |<report>&leak;</report>
                """.trimMargin()
            )
        }

        // Act
        val exception = assertThrows<SAXParseException> { testStrategy.parseXML(report.absolutePath) }

        // Assert
        assertThat(exception.message).contains("\"leak\" was referenced, but not declared")
    }

    companion object {
        private const val SECRET = "top-secret-content"
    }
}
