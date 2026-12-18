package de.maibornwolff.codecharta.analysers.parsers.gitlog

import de.maibornwolff.codecharta.analysers.filters.mergefilter.MergeFilter
import de.maibornwolff.codecharta.analysers.parsers.gitlog.converter.ProjectConverter
import de.maibornwolff.codecharta.analysers.parsers.gitlog.input.metrics.MetricsFactory
import de.maibornwolff.codecharta.analysers.parsers.gitlog.parser.git.GitLogNumstatRawParserStrategy
import de.maibornwolff.codecharta.analysers.parsers.gitlog.parser.git.helper.GitPathUnquoter
import de.maibornwolff.codecharta.model.ClustersLens
import de.maibornwolff.codecharta.model.Project
import de.maibornwolff.codecharta.model.nodeIdsOf
import de.maibornwolff.codecharta.serialization.ProjectDeserializer
import de.maibornwolff.codecharta.serialization.ProjectSerializer
import java.io.File
import java.io.InputStream
import java.io.PrintStream
import java.nio.charset.Charset
import java.nio.file.Files

internal class GitLogProjectBuilder(
    private val input: InputStream = System.`in`,
    private val output: PrintStream = System.out,
    private val error: PrintStream = System.err
) {
    fun build(
        gitLogFile: File,
        gitLsFile: File,
        outputFilePath: String?,
        addAuthor: Boolean,
        silent: Boolean,
        compress: Boolean,
        clusters: ClustersLens = ClustersLens()
    ) {
        var project = createProjectFromLog(gitLogFile, gitLsFile, addAuthor, silent).withClusters(clusters)

        val pipedProject = ProjectDeserializer.deserializeProject(input)
        if (pipedProject != null) {
            project = MergeFilter.mergePipedWithCurrentProject(pipedProject, project)
        }

        ProjectSerializer.serializeToFileOrStream(project, outputFilePath, output, compress)
    }

    // The log maps only files it saw; a file tracked at HEAD without a log entry has no node to join onto.
    private fun Project.withClusters(clusters: ClustersLens): Project {
        if (!clusters.carriesData) return this
        val lensesWithClusters = lenses.copy(clusters = clusters.keepingMembersOf(nodeIdsOf(rootNode)))
        return Project(projectName, listOf(rootNode), apiVersion, lensesWithClusters, blacklist, commitHash)
    }

    private fun createProjectFromLog(gitLogFile: File, gitLsFile: File, containsAuthors: Boolean, silent: Boolean): Project {
        val encoding = LogEncoding.determine(gitLogFile)
        if (!silent) error.println("Assumed encoding $encoding")
        val charset = Charset.forName(encoding)
        val namesInProject = readFileNameListFile(gitLsFile, charset)
        val lines = Files.lines(gitLogFile.toPath(), charset)
        val projectCreator = GitLogProjectCreator(
            GitLogNumstatRawParserStrategy(),
            MetricsFactory(NON_CHURN_METRICS),
            ProjectConverter(containsAuthors),
            gitLogFile.length(),
            silent
        )
        return projectCreator.parse(lines, namesInProject)
    }

    // Read with the SAME charset resolved for the git-log, so the ls-files listing and the git-log
    // paths agree byte-for-byte. Unquote here too so a C-quoted path matches on both sides; otherwise
    // its file would silently lose its git metrics.
    private fun readFileNameListFile(path: File, charset: Charset): List<String> =
        path.inputStream().bufferedReader(charset).useLines { lines -> lines.map(GitPathUnquoter::unquote).toList() }

    companion object {
        private val NON_CHURN_METRICS = listOf(
            "age_in_weeks",
            "number_of_authors",
            "number_of_commits",
            "number_of_renames",
            "range_of_weeks_with_commits",
            "successive_weeks_of_commits",
            "weeks_with_commits",
            "highly_coupled_files",
            "median_coupled_files",
            "feat_commits",
            "fix_commits",
            "docs_commits",
            "style_commits",
            "refactor_commits",
            "hotfix_commits",
            "test_commits",
            "semantic_commit_ratio",
            "hotfix_commit_ratio"
        )
    }
}
