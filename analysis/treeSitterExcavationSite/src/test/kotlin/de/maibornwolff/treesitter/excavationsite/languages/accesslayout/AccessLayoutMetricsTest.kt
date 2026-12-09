package de.maibornwolff.treesitter.excavationsite.languages.accesslayout

import de.maibornwolff.treesitter.excavationsite.api.Language
import de.maibornwolff.treesitter.excavationsite.api.TreeSitterMetrics
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class AccessLayoutMetricsTest {
    private val form = """
        Version =20
        Begin Form
            RecordSource ="qryOrderList"
            OnOpen ="[Event Procedure]"
            Begin
                Begin Section
                    Begin
                        Begin TextBox
                            ControlSource ="=IIf([Paid] And [Shipped],\"Done\",\"Open\")"
                        End
                        Begin ComboBox
                            RowSource ="SELECT Products.ProductID FROM Products WHERE Products.Discontinued = False Or "
                                "Products.Stock > 0;"
                        End
                        Begin Label
                            Caption ="Status"
                        End
                    End
                End
            End
        End
        CodeBehindForm
        Private Sub Form_Open(Cancel As Integer)
            If Cancel Then Exit Sub
        End Sub
    """.trimIndent()

    @Test
    fun `should add the real lines and the routines of the code behind the form to those of the layout`() {
        // Act
        val result = TreeSitterMetrics.parse(form, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.realLinesOfCode).isEqualTo(6.0)
        assertThat(result.numberOfFunctions).isEqualTo(1.0)
    }

    @Test
    fun `should count every line of the file, the code behind the form included`() {
        // Act
        val result = TreeSitterMetrics.parse(form, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.linesOfCode).isEqualTo(form.lines().size.toDouble())
    }

    @Test
    fun `should add the decisions of the code behind the form to those of the expressions and the SQL`() {
        // Act
        val result = TreeSitterMetrics.parse(form, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.logicComplexity).isEqualTo(4.0)
        assertThat(result.complexity).isEqualTo(5.0)
    }

    @Test
    fun `should measure the routines of the code behind the form per function`() {
        // Act
        val result = TreeSitterMetrics.parse(form, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.perFunctionMetrics["max_complexity_per_function"]).isEqualTo(1.0)
        assertThat(result.perFunctionMetrics["max_parameters_per_function"]).isEqualTo(1.0)
    }

    @Test
    fun `should add the comments of the code behind a report`() {
        // Arrange
        val report = """
            Begin Report
                Caption ="Invoice"
            End
            CodeBehindReport
            Attribute VB_GlobalNameSpace = False
            Option Compare Database
            ' Hides the empty detail
            Private Sub Detail_Format(Cancel As Integer, FormatCount As Integer)
                Cancel = IsNull(Me!InvoiceID)
            End Sub
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(report, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.commentLines).isEqualTo(1.0)
        assertThat(result.numberOfFunctions).isEqualTo(1.0)
    }

    @Test
    fun `should count the controls of the sections`() {
        // Act
        val result = TreeSitterMetrics.parse(form, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.numberOfControls).isEqualTo(3.0)
    }

    @Test
    fun `should report a layout without code as one without real lines of code, and count no line after its last`() {
        // Arrange
        val report = "Begin Report\n    Caption =\"Empty\"\nEnd\n"

        // Act
        val result = TreeSitterMetrics.parse(report, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.realLinesOfCode).isEqualTo(0.0)
        assertThat(result.complexity).isEqualTo(0.0)
        assertThat(result.numberOfControls).isEqualTo(0.0)
        assertThat(result.linesOfCode).isEqualTo(3.0)
    }

    @Test
    fun `should add the actions, conditions and decisions of an embedded macro`() {
        // Arrange
        val report = """
            Begin Report
                Begin
                    Begin Section
                        Begin
                            Begin CommandButton
                                OnClickEmMacro = Begin
                                    Version =196611
                                    Begin
                                        Condition ="[Paid] Or [Shipped]"
                                        Action ="OpenReport"
                                        Argument ="rptInvoice"
                                    End
                                    Begin
                                        Comment ="Prints the invoice"
                                    End
                                End
                            End
                        End
                    End
                End
            End
        """.trimIndent()

        // Act
        val result = TreeSitterMetrics.parse(report, Language.ACCESS_LAYOUT)

        // Assert
        assertThat(result.realLinesOfCode).isEqualTo(2.0)
        assertThat(result.complexity).isEqualTo(2.0)
        assertThat(result.commentLines).isEqualTo(1.0)
        assertThat(result.numberOfControls).isEqualTo(1.0)
    }
}
