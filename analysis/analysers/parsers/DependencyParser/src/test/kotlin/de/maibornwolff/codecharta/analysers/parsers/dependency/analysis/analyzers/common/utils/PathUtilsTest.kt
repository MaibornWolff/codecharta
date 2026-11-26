package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.utils

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.common.model.toImport
import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Path
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.io.File

class PathUtilsTest {
    @Test
    fun `should resolve relative import on same directory`() {
        // Arrange
        val import = "./MyImport".toImport()
        val relativePath = Path("test/utils/PathUtilsTest.kt".split('/'))

        // Act
        val resolvedPath = resolveRelativePath(import, relativePath)

        // Assert
        val expected = listOf("test", "utils", "MyImport")
        assertThat(resolvedPath.parts)
            .containsExactlyElementsOf(expected)
    }

    @Test
    fun `should resolve relative import on nested directory`() {
        // Arrange
        val import = "../MyImport".toImport()
        val relativePath = Path("test/utils/PathUtilsTest.kt".split('/'))

        // Act
        val resolvedPath = resolveRelativePath(import, relativePath)

        // Assert
        val expected = listOf("test", "MyImport")
        assertThat(resolvedPath.parts)
            .containsExactlyElementsOf(expected)
    }

    @Test
    fun `should convert absolute path to relative path using unix-style separators`() {
        // Arrange
        val analysisRoot = File("src/test/resources/rootdirectorywalker")
        val absolutePath = File(analysisRoot, "subdir/MyFile.java")

        // Act
        val result = toRelativePath(absolutePath, analysisRoot)

        // Assert
        assertThat(result.parts).containsExactly("subdir", "MyFile_java")
    }

    @Test
    fun `should strip extension when converting to relative path`() {
        // Arrange
        val analysisRoot = File("src/test/resources/rootdirectorywalker")
        val absolutePath = File(analysisRoot, "components/App.ts")

        // Act
        val result = toRelativePath(absolutePath, analysisRoot, stripExtension = true)

        // Assert
        assertThat(result.parts).containsExactly("components", "App")
    }

    @Test
    fun `should produce relative path for file in root`() {
        // Arrange
        val analysisRoot = File("src/test/resources/rootdirectorywalker")
        val absolutePath = File(analysisRoot, "Sample.java")

        // Act
        val result = toRelativePath(absolutePath, analysisRoot)

        // Assert
        assertThat(result.parts).containsExactly("Sample_java")
    }

    @Test
    fun `should strip vue extension when converting to relative path`() {
        // Arrange
        val analysisRoot = File("src/test/resources/rootdirectorywalker")
        val absolutePath = File(analysisRoot, "views/Home.vue")

        // Act
        val result = toRelativePath(absolutePath, analysisRoot, stripExtension = true)

        // Assert
        assertThat(result.parts).containsExactly("views", "Home")
    }

    @Test
    fun `should strip every source file extension regardless of case`() {
        // Act
        val stripped = listOf("a.ts", "b.MTS", "c.cts", "d.mjs", "e.cjs", "f.jsx", "g.vue", "h.css").map { it.stripSourceFileExtension() }

        // Assert
        assertThat(stripped).containsExactly("a", "b", "c", "d", "e", "f", "g", "h.css")
    }

    @Test
    fun `should drop empty and current folder segments and step out of a folder for a parent segment`() {
        // Arrange
        val segments = listOf("lib", "", ".", "model", "..", "src", "dice.dart")

        // Act
        val normalized = normalizedSegments(segments)

        // Assert
        assertThat(normalized).containsExactly("lib", "src", "dice.dart")
    }

    @Test
    fun `should give no path for one that steps out of the analysis root`() {
        // Arrange
        val segments = listOf("lib", "..", "..", "outside.dart")

        // Act
        val normalized = normalizedSegments(segments)

        // Assert
        assertThat(normalized).isNull()
    }

    @Test
    fun `should count the leading segments two paths share`() {
        // Arrange
        val first = listOf("packages", "core", "lib")
        val second = listOf("packages", "core", "test", "a.dart")

        // Act
        val shared = sharedPrefixLength(first, second)

        // Assert
        assertThat(shared).isEqualTo(2)
    }

    @Test
    fun `should skip hidden folders and the listed ones but no other`() {
        // Arrange
        val names = listOf(".git", "build", "lib")

        // Act
        val skipped = names.map { isHiddenOrSkippedFolder(it, setOf("build")) }

        // Assert
        assertThat(skipped).containsExactly(true, true, false)
    }
}
