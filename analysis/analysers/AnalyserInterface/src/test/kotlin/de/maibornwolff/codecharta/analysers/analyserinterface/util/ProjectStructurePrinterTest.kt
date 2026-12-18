package de.maibornwolff.codecharta.analysers.analyserinterface.util

import de.maibornwolff.codecharta.model.Project
import de.maibornwolff.codecharta.serialization.ProjectDeserializer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream

class ProjectStructurePrinterTest {
    private lateinit var sampleProject: Project
    private val outContent = ByteArrayOutputStream()

    @BeforeEach
    fun loadSampleProject() {
        sampleProject = File("src/test/resources/sample_project.cc.json").bufferedReader().use {
            ProjectDeserializer.deserializeProject(it)
        }
    }

    @Test
    fun `should print the nodes up to the max hierarchy level`() {
        // Arrange
        val projectStructurePrinter = ProjectStructurePrinter(sampleProject, PrintStream(outContent))

        // Act
        projectStructurePrinter.printProjectStructure(2)

        // Assert
        assertThat(outContent.toString()).contains(listOf("root", "src", "main", "test"))
    }

    @Test
    fun `should not print nodes deeper than the max hierarchy level`() {
        // Arrange
        val projectStructurePrinter = ProjectStructurePrinter(sampleProject, PrintStream(outContent))

        // Act
        projectStructurePrinter.printProjectStructure(1)

        // Assert
        assertThat(outContent.toString()).doesNotContain(listOf("main", "test"))
    }

    @Test
    fun `should print all nodes when the max hierarchy level is deeper than the hierarchy`() {
        // Arrange
        val projectStructurePrinter = ProjectStructurePrinter(sampleProject, PrintStream(outContent))

        // Act
        projectStructurePrinter.printProjectStructure(99)

        // Assert
        assertThat(outContent.toString()).contains(listOf("root", "file1.java"))
    }

    @Test
    fun `should indent each node by its hierarchy level`() {
        // Arrange
        val projectStructurePrinter = ProjectStructurePrinter(sampleProject, PrintStream(outContent))

        // Act
        projectStructurePrinter.printProjectStructure(99)

        // Assert
        assertThat(outContent.toString()).contains(listOf("root", "- src", "- - - file1.java"))
    }
}
