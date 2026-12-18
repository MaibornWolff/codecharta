package de.maibornwolff.codecharta.analysers.analyserinterface.util

import de.maibornwolff.codecharta.model.Node
import de.maibornwolff.codecharta.model.Project
import java.io.PrintStream

class ProjectStructurePrinter(private val project: Project, private val output: PrintStream = System.out) {
    fun printProjectStructure(maxDepth: Int) {
        printNodeRecursively(maxDepth, 0, project.rootNode)
    }

    private fun printNodeRecursively(maxDepth: Int, currentDepth: Int, node: Node) {
        if (maxDepth < currentDepth) return

        output.println("- ".repeat(currentDepth) + node.name)
        node.children.forEach {
            printNodeRecursively(maxDepth, currentDepth + 1, it)
        }
    }
}
