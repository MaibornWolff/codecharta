package de.maibornwolff.codecharta.analysers.parsers.unified.metriccollectors

import de.maibornwolff.treesitter.excavationsite.api.AvailableFileMetrics
import de.maibornwolff.treesitter.excavationsite.api.Language
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class AccessLayoutCollectorTest {
    @Test
    fun `should measure a report layout that Access wrote in UTF-16`(
        @TempDir root: File
    ) {
        // Arrange
        val layout = """
            Begin Report
                Begin
                    Begin Section
                        Begin
                            Begin TextBox
                                ControlSource ="=IIf([Menge] > 0,\"Übersicht\",\"\")"
                            End
                        End
                    End
                End
            End
        """.trimIndent()
        val report = root.resolve("rptÜbersicht.report")
        report.writeBytes(byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + layout.toByteArray(Charsets.UTF_16LE))
        val collector = TreeSitterLibraryCollector(Language.ACCESS_LAYOUT)

        // Act
        val result = collector.collectMetricsForFile(report)

        // Assert
        assertThat(result.attributes[AvailableFileMetrics.REAL_LINES_OF_CODE.metricName]).isEqualTo(1.0)
        assertThat(result.attributes[AvailableFileMetrics.COMPLEXITY.metricName]).isEqualTo(1.0)
        assertThat(result.attributes[AvailableFileMetrics.NUMBER_OF_CONTROLS.metricName]).isEqualTo(1.0)
    }

    @Test
    fun `should measure the code behind a form that Access wrote in UTF-16 with Windows line endings`(
        @TempDir root: File
    ) {
        // Arrange
        val layout = listOf(
            "Begin Form",
            "    Caption =\"Stall\"",
            "End",
            "CodeBehindForm",
            "Attribute VB_GlobalNameSpace = False",
            "Option Explicit",
            "Private Sub Form_Current()",
            "    ' Zeigt die Rüstungsklasse des Zentauren",
            "    If Me!ArmorClass > 15 Then Me!lblArmor.Caption = \"Gepanzert\"",
            "End Sub"
        ).joinToString("\r\n", postfix = "\r\n")
        val form = root.resolve("frmStable.form")
        form.writeBytes(byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + layout.toByteArray(Charsets.UTF_16LE))
        val collector = TreeSitterLibraryCollector(Language.ACCESS_LAYOUT)

        // Act
        val result = collector.collectMetricsForFile(form)

        // Assert
        assertThat(result.attributes[AvailableFileMetrics.NUMBER_OF_FUNCTIONS.metricName]).isEqualTo(1.0)
        assertThat(result.attributes[AvailableFileMetrics.COMMENT_LINES.metricName]).isEqualTo(1.0)
        assertThat(result.attributes[AvailableFileMetrics.LINES_OF_CODE.metricName]).isEqualTo(10.0)
    }
}
