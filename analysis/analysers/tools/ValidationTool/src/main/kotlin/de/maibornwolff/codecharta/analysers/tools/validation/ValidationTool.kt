package de.maibornwolff.codecharta.analysers.tools.validation

import de.maibornwolff.codecharta.analysers.analyserinterface.AnalyserDialogInterface
import de.maibornwolff.codecharta.analysers.analyserinterface.AnalyserInterface
import de.maibornwolff.codecharta.util.CodeChartaConstants
import de.maibornwolff.codecharta.util.InputHelper
import picocli.CommandLine
import java.io.File
import java.io.FileInputStream

@CommandLine.Command(
    name = ValidationTool.NAME,
    description = [ValidationTool.DESCRIPTION],
    footer = [CodeChartaConstants.GENERIC_FOOTER]
)
class ValidationTool : AnalyserInterface {
    @CommandLine.Option(names = ["-h", "--help"], usageHelp = true, description = ["displays this help and exits"])
    var help: Boolean = false

    @CommandLine.Parameters(index = "0", arity = "1", paramLabel = "FILE", description = ["file to validate"])
    var file: File? = null

    @CommandLine.Option(
        names = ["--plugin"],
        paramLabel = "PLUGIN",
        description = ["plugin (.ccplugin) to check the content of its lens against; repeat for several plugins"]
    )
    var plugins: Array<File> = arrayOf()

    override val name = NAME
    override val description = DESCRIPTION

    companion object {
        const val NAME = "check"
        const val DESCRIPTION = "validates cc.json files"

        const val SCHEMA_PATH = "cc.json"
    }

    override fun call(): Unit? {
        require(InputHelper.isInputValidAndNotNull(arrayOf(file), canInputContainFolders = false)) {
            "Input invalid file for ValidationTool, stopping execution..."
        }

        require(plugins.isEmpty() || InputHelper.isInputValid(plugins, canInputContainFolders = false)) {
            "Input invalid plugin file for ValidationTool, stopping execution..."
        }

        EveritValidator(SCHEMA_PATH, readPluginManifests()).validate(FileInputStream(file!!.absoluteFile))

        return null
    }

    private fun readPluginManifests(): List<PluginManifest> {
        val manifests = plugins.map { PluginManifestReader.read(it) }
        val duplicateIds = manifests.groupBy { it.id }.filterValues { it.size > 1 }.keys
        require(duplicateIds.isEmpty()) { "More than one --plugin declares the plugin id ${duplicateIds.joinToString()}." }
        return manifests
    }

    override fun getDialog(): AnalyserDialogInterface = Dialog

    override fun isApplicable(resourceToBeParsed: String): Boolean = false
}
