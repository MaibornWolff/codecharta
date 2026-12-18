package de.maibornwolff.codecharta.analysers.tools.inspection

import de.maibornwolff.codecharta.analysers.analyserinterface.AnalyserDialogInterface
import de.maibornwolff.codecharta.analysers.analyserinterface.AnalyserInterface
import de.maibornwolff.codecharta.analysers.analyserinterface.util.ProjectStructurePrinter
import de.maibornwolff.codecharta.model.Project
import de.maibornwolff.codecharta.serialization.ProjectDeserializer
import de.maibornwolff.codecharta.util.CodeChartaConstants
import de.maibornwolff.codecharta.util.InputHelper
import de.maibornwolff.codecharta.util.Logger
import picocli.CommandLine
import java.io.File
import java.io.InputStream
import java.io.PrintStream

@CommandLine.Command(
    name = InspectionTool.NAME,
    description = [InspectionTool.DESCRIPTION],
    footer = [CodeChartaConstants.GENERIC_FOOTER]
)
class InspectionTool(private val input: InputStream = System.`in`, private val output: PrintStream = System.out) :
    AnalyserInterface,
    CommandLine.IExitCodeGenerator {
    @CommandLine.Option(names = ["-h", "--help"], usageHelp = true, description = ["displays this help and exits"])
    var help: Boolean = false

    @CommandLine.Parameters(arity = "0..1", paramLabel = "FILE", description = ["input project file"])
    private var source: File? = null

    @CommandLine.Option(
        names = ["-l", "--levels", "-d", "--depth"],
        description = ["prints first x levels of project hierarchy"]
    )
    private var level: Int = 1

    private lateinit var project: Project

    // Non-zero when a named input file could not be read, so `ccsh inspect <file>` fails detectably in scripts.
    private var exitCode = 0

    override val name = NAME
    override val description = DESCRIPTION

    companion object {
        const val NAME = "inspect"
        const val DESCRIPTION = "prints the structure of cc.json files"

        @JvmStatic
        fun mainWithInOut(input: InputStream, output: PrintStream, args: Array<String>) {
            CommandLine(InspectionTool(input, output)).execute(*args)
        }
    }

    override fun call(): Unit? {
        project = readProject() ?: return null

        ProjectStructurePrinter(project, output).printProjectStructure(level)

        return null
    }

    override fun getExitCode(): Int = exitCode

    private fun readProject(): Project? {
        if (source == null) {
            return ProjectDeserializer.deserializeProject(input)
        }

        require(InputHelper.isInputValid(arrayOf(source!!), canInputContainFolders = false)) {
            "Input invalid file for InspectionTool, stopping execution..."
        }

        val input = source!!.inputStream()
        return try {
            ProjectDeserializer.deserializeProject(input)
        } catch (e: Exception) {
            val sourceName = source!!.name
            Logger.error {
                "$sourceName could not be read and is therefore skipped: ${e.message}"
            }
            // A named input file that cannot be read is a hard failure: signal a non-zero exit so scripts detect it.
            exitCode = 1
            null
        }
    }

    override fun getDialog(): AnalyserDialogInterface = Dialog

    override fun isApplicable(resourceToBeParsed: String): Boolean = false
}
