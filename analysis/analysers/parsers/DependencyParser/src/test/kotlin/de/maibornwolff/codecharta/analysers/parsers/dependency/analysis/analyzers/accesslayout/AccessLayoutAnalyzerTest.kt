package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.accesslayout

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.FileInfo
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Type
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.TypeOfUsage
import de.maibornwolff.codecharta.analysers.parsers.dependency.input.SupportedLanguage
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.tuple
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class AccessLayoutAnalyzerTest {
    @TempDir
    lateinit var root: File

    private fun withFiles(vararg files: Pair<String, String>) {
        files.forEach { (path, content) -> root.resolve(path).also { it.parentFile.mkdirs() }.writeText(content.trimIndent()) }
    }

    private fun usedTypesOf(physicalPath: String): Set<Type> {
        val content = root.resolve(physicalPath).readText()
        return AccessLayoutAnalyzer(FileInfo(SupportedLanguage.ACCESS_LAYOUT, physicalPath, content, root))
            .analyze()
            .nodes
            .single()
            .usedTypes
    }

    @Test
    fun `should use what the code behind names when the run holds no module of the form`() {
        // Arrange
        withFiles(
            "forms/frmStable.form" to """
                Begin Form
                    Caption ="Stable"
                End
                CodeBehindForm
                Attribute VB_GlobalNameSpace = False
                Option Compare Database

                Private Sub Form_Load()
                    Me.Caption = modStable.HerdTitle()
                    RefreshStable
                End Sub

                Private Sub RefreshStable()
                End Sub
            """,
            "modules/modStable.bas" to """
                Attribute VB_Name = "modStable"
                Public Function HerdTitle() As String
                End Function
            """
        )

        // Act
        val usedTypes = usedTypesOf("forms/frmStable.form")

        // Assert
        assertThat(usedTypes.map { it.name }).containsExactly("modStable.HerdTitle")
    }

    @Test
    fun `should keep the kind of usage the code behind writes`() {
        // Arrange
        withFiles(
            "reports/rptHerd.report" to """
                Begin Report
                    Caption ="Herd"
                End
                CodeBehindReport
                Option Compare Database

                Private Sub Report_Open(Cancel As Integer)
                    Dim leader As New Centaur
                End Sub
            """,
            "classes/Centaur.cls" to """
                VERSION 1.0 CLASS
                BEGIN
                  MultiUse = -1  'True
                END
                Attribute VB_Name = "Centaur"
            """
        )

        // Act
        val usedTypes = usedTypesOf("reports/rptHerd.report")

        // Assert
        assertThat(usedTypes).extracting({ it.name }, { it.usageSource }).contains(tuple("Centaur", TypeOfUsage.INSTANTIATION))
    }

    @Test
    fun `should ignore the code behind when the run holds the module of the form`() {
        // Arrange
        val codeBehind = """
            Private Sub Form_Load()
                Me.Caption = modStable.HerdTitle()
            End Sub
        """.trimIndent()
        withFiles(
            "forms/frmPaddock.form" to "Begin Form\n    Caption =\"Paddock\"\nEnd\nCodeBehindForm\n$codeBehind",
            "forms/frmPaddock.cls" to "VERSION 1.0 CLASS\nBEGIN\nEND\nAttribute VB_Name = \"Form_frmPaddock\"\n$codeBehind",
            "modules/modStable.bas" to "Attribute VB_Name = \"modStable\"\nPublic Function HerdTitle() As String\nEnd Function"
        )

        // Act
        val usedTypes = usedTypesOf("forms/frmPaddock.form")

        // Assert
        assertThat(usedTypes).isEmpty()
    }
}
