package de.maibornwolff.codecharta.analysers.tools.validation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import picocli.CommandLine
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream

class ValidationToolTest {
    @TempDir
    lateinit var directory: File

    private val errContent = ByteArrayOutputStream()
    private val originalErr = System.err

    @BeforeEach
    fun captureErrors() {
        System.setErr(PrintStream(errContent))
    }

    @AfterEach
    fun restoreErrors() {
        System.setErr(originalErr)
    }

    private fun mapWithLenses(lenses: String): File = File(directory, "map.cc.json").apply {
        writeText(
            """{"meta":{"projectName":"p","apiVersion":"2.1","checksum":"x"},""" +
                """"files":[{"id":"root-id","name":"root","type":"Folder","children":[{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
                """"lenses":{$lenses}}"""
        )
    }

    private fun check(vararg args: String): Int = CommandLine(ValidationTool()).execute(*args)

    @Test
    fun `should succeed when every plugin lens matches the plugin given for it`() {
        // Arrange
        val map = mapWithLenses(""""plugin:report":{"dataVersion":1,"nodes":{"app-id":{"isTest":true}}}""")
        val tags = writePluginPackage(directory, """{"id":"tags","name":"Tags","version":"1.0.0","apiVersion":1}""")

        // Act
        val exitCode = check(map.path, "--plugin", writePluginPackage(directory, REPORT_MANIFEST).path, "--plugin", tags.path)

        // Assert
        assertThat(exitCode).isZero()
    }

    @Test
    fun `should fail when a plugin lens does not match the plugin given for it`() {
        // Arrange
        val map = mapWithLenses(""""plugin:report":{"dataVersion":1,"nodes":{"app-id":{"isTest":"yes"}}}""")

        // Act
        val exitCode = check(map.path, "--plugin", writePluginPackage(directory, REPORT_MANIFEST).path)

        // Assert
        assertThat(exitCode).isNotZero()
        assertThat(errContent.toString()).contains("plugin:report").contains("app-id")
    }

    @Test
    fun `should succeed when no plugin is given for a plugin lens`() {
        // Arrange
        val map = mapWithLenses(""""plugin:report":{"dataVersion":1,"nodes":{"app-id":{"isTest":"yes"}}}""")

        // Act
        val exitCode = check(map.path)

        // Assert
        assertThat(exitCode).isZero()
    }

    @Test
    fun `should fail when two plugins given declare the same id`() {
        // Arrange
        val map = mapWithLenses("")
        val first = writePluginPackage(directory, REPORT_MANIFEST)
        val second = writePluginPackage(directory, REPORT_MANIFEST)

        // Act
        val exitCode = check(map.path, "--plugin", first.path, "--plugin", second.path)

        // Assert
        assertThat(exitCode).isNotZero()
        assertThat(errContent.toString()).contains("report")
    }

    @Test
    fun `should fail when a plugin given does not exist`() {
        // Arrange
        val map = mapWithLenses("")

        // Act
        val exitCode = check(map.path, "--plugin", File(directory, "missing.ccplugin").path)

        // Assert
        assertThat(exitCode).isNotZero()
    }
}
