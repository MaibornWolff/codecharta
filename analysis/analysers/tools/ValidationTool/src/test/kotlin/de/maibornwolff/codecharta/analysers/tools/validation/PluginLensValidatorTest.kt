package de.maibornwolff.codecharta.analysers.tools.validation

import de.maibornwolff.codecharta.util.Logger
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PluginLensValidatorTest {
    @TempDir
    lateinit var directory: File

    private val warnings = mutableListOf<() -> String>()

    @BeforeEach
    fun captureWarnings() {
        mockkObject(Logger)
        every { Logger.warn(capture(warnings)) } returns Unit
    }

    @AfterEach
    fun releaseLogger() {
        unmockkObject(Logger)
    }

    private fun validatorFor(vararg manifests: String): EveritValidator =
        EveritValidator(ValidationTool.SCHEMA_PATH, manifests.map { PluginManifestReader.read(writePluginPackage(directory, it)) })

    private fun documentWithLenses(lenses: String) = """{"meta":{"projectName":"p","apiVersion":"2.1","checksum":"x"},""" +
        """"files":[{"id":"root-id","name":"root","type":"Folder","children":[{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
        """"lenses":{$lenses}}"""

    private fun failureOf(validator: EveritValidator, lenses: String): String =
        assertThrows<PluginLensException> { validator.validate(documentWithLenses(lenses).byteInputStream()) }.message!!

    @Test
    fun `should accept a plugin lens that matches what its plugin declares`() {
        // Arrange
        val lens = """"plugin:report":{"dataVersion":1,"nodes":{"app-id":{"isTest":true},"root-id":{}},"data":{"commits":[]}}"""

        // Act + Assert
        assertDoesNotThrow { validatorFor(REPORT_MANIFEST).validate(documentWithLenses(lens).byteInputStream()) }
    }

    @Test
    fun `should reject a plugin lens whose data version differs from its plugin and name both`() {
        // Act
        val message = failureOf(validatorFor(REPORT_MANIFEST), """"plugin:report":{"dataVersion":2}""")

        // Assert
        assertThat(message).contains("plugin:report").contains("dataVersion 2").contains("1.4.0").contains("1")
    }

    @Test
    fun `should reject a node entry that does not match the node schema and name the node`() {
        // Act
        val message = failureOf(validatorFor(REPORT_MANIFEST), """"plugin:report":{"dataVersion":1,"nodes":{"app-id":{"isTest":"yes"}}}""")

        // Assert
        assertThat(message).contains("plugin:report").contains("app-id").contains("isTest")
    }

    @Test
    fun `should reject a node entry for a node the file does not declare`() {
        // Act
        val message = failureOf(validatorFor(REPORT_MANIFEST), """"plugin:report":{"dataVersion":1,"nodes":{"ghost-id":{}}}""")

        // Assert
        assertThat(message).contains("plugin:report").contains("ghost-id")
    }

    @Test
    fun `should reject data that does not match the data schema`() {
        // Act
        val message = failureOf(validatorFor(REPORT_MANIFEST), """"plugin:report":{"dataVersion":1,"data":{"commits":5}}""")

        // Assert
        assertThat(message).contains("plugin:report").contains("data").contains("commits")
    }

    @Test
    fun `should reject every part the plugin declares no schema for`() {
        // Arrange
        val validator = validatorFor("""{"id":"tags","name":"Tags","version":"2.0.0","apiVersion":1,"lens":{"dataVersion":1}}""")

        // Act
        val message = failureOf(validator, """"plugin:tags":{"dataVersion":1,"nodes":{"app-id":{}},"data":[]}""")

        // Assert
        assertThat(message).contains("nodeSchema").contains("dataSchema")
    }

    @Test
    fun `should read an empty nodes map as no node entries, which needs no node schema`() {
        // Arrange
        val validator = validatorFor("""{"id":"tags","name":"Tags","version":"2.0.0","apiVersion":1,"lens":{"dataVersion":1}}""")

        // Act + Assert
        assertDoesNotThrow { validator.validate(documentWithLenses(""""plugin:tags":{"dataVersion":1,"nodes":{}}""").byteInputStream()) }
    }

    @Test
    fun `should reject a plugin lens whose plugin declares no lens`() {
        // Arrange
        val validator = validatorFor("""{"id":"viewer","name":"Viewer","version":"1.0.0","apiVersion":1}""")

        // Act
        val message = failureOf(validator, """"plugin:viewer":{"dataVersion":1}""")

        // Assert
        assertThat(message).contains("plugin:viewer").contains("declares no lens")
    }

    @Test
    fun `should report the problems of every plugin lens at once`() {
        // Arrange
        val validator =
            validatorFor(REPORT_MANIFEST, """{"id":"tags","name":"Tags","version":"2.0.0","apiVersion":1,"lens":{"dataVersion":1}}""")

        // Act
        val message = failureOf(validator, """"plugin:report":{"dataVersion":3},"plugin:tags":{"dataVersion":4}""")

        // Assert
        assertThat(message).contains("plugin:report").contains("plugin:tags")
    }

    @Test
    fun `should only warn about a plugin lens whose plugin was not given`() {
        // Arrange
        val lens = """"plugin:unknown":{"dataVersion":1,"nodes":{"ghost-id":5}}"""

        // Act
        validatorFor(REPORT_MANIFEST).validate(documentWithLenses(lens).byteInputStream())

        // Assert
        assertThat(warnings.map { it() }).anyMatch { it.contains("plugin:unknown") }
    }
}
