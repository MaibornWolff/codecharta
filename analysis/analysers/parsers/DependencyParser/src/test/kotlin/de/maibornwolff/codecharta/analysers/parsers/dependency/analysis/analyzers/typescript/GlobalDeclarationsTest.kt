package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.typescript

import de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.model.Path
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GlobalDeclarationsTest {
    private fun File.withFile(path: String, content: String): File = resolve(path).also {
        it.parentFile.mkdirs()
        it.writeText(content)
    }

    @Test
    fun `should find each global of a name, of script files and of declare global blocks, none of a module`(
        @TempDir root: File
    ) {
        // Arrange
        root.withFile("types/a.d.ts", "interface Registry { a: number }")
        root.withFile("types/b.d.ts", "interface Registry { b: number }")
        root.withFile("setup.ts", "export {}\ndeclare global { interface Settings { debug: boolean } }")
        root.withFile("registry.ts", "export class Registry {}")
        root.withFile("node_modules/lib/index.d.ts", "interface Settings {}")

        // Act
        val globals = GlobalDeclarations.of(root)

        // Assert
        assertThat(globals.targetsOf("Registry", "app.ts")).containsExactly(
            Path(listOf("types", "a.d", "Registry")),
            Path(listOf("types", "b.d", "Registry"))
        )
        assertThat(globals.targetsOf("Settings", "app.ts")).containsExactly(Path(listOf("setup", "Settings")))
        assertThat(globals.targetsOf("Shell", "app.ts")).isNull()
    }

    @Test
    fun `should mean the member a global namespace declares and nothing for a member it does not declare`(
        @TempDir root: File
    ) {
        // Arrange
        root.withFile("types/intl.d.ts", "export {}\ndeclare global { namespace Intl { class DurationFormat {} } }")

        // Act
        val globals = GlobalDeclarations.of(root)

        // Assert
        assertThat(globals.targetsOf("Intl.DurationFormat.prototype", "app.ts"))
            .containsExactly(Path(listOf("types", "intl.d", "Intl", "DurationFormat")))
        assertThat(globals.targetsOf("Intl.Collator", "app.ts")).isEmpty()
        assertThat(globals.targetsOf("Intl", "app.ts")).containsExactly(Path(listOf("types", "intl.d", "Intl")))
    }

    @Test
    fun `should mean a global class itself for a member of it`(
        @TempDir root: File
    ) {
        // Arrange
        root.withFile("tavern.d.ts", "declare class Tavern { static open(): void }")

        // Act
        val targets = GlobalDeclarations.of(root).targetsOf("Tavern.open", "app.ts")

        // Assert
        assertThat(targets).containsExactly(Path(listOf("tavern.d", "Tavern")))
    }

    @Test
    fun `should only see the globals of the program of the using file, by the nearest tsconfig or jsconfig`(
        @TempDir root: File
    ) {
        // Arrange
        root.withFile("web/tsconfig.json", "{}")
        root.withFile("web/src/cellar.d.ts", "interface Barrel { size: number }")
        root.withFile("scripts/jsconfig.json", "{}")
        root.withFile("scripts/cellar.d.ts", "interface Barrel { size: number }")
        root.withFile("fixtures/cellar.d.ts", "interface Barrel { size: number }")

        // Act
        val globals = GlobalDeclarations.of(root)

        // Assert
        assertThat(globals.targetsOf("Barrel", "web/src/app/tap.ts")).containsExactly(Path(listOf("web", "src", "cellar.d", "Barrel")))
        assertThat(globals.targetsOf("Barrel", "scripts/tap.js")).containsExactly(Path(listOf("scripts", "cellar.d", "Barrel")))
        assertThat(globals.targetsOf("Barrel", "fixtures/tap.ts")).containsExactly(Path(listOf("fixtures", "cellar.d", "Barrel")))
        assertThat(globals.targetsOf("Barrel", "tap.ts")).containsExactly(Path(listOf("fixtures", "cellar.d", "Barrel")))
    }
}
