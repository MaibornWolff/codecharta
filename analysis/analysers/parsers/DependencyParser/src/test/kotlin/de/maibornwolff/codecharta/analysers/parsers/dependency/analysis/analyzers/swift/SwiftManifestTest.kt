package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.swift

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class SwiftManifestTest {
    @Test
    fun `should read the name, kind and path of each target`() {
        // Arrange
        val manifest = """
            let package = Package(
                name: "Cellar",
                targets: [
                    .target(name: "Cellar", dependencies: [.product(name: "Logging", package: "swift-log")]),
                    .executableTarget(name: "cellar-cli", path: "Sources/CLI"),
                    .testTarget(name: "CellarTests", dependencies: ["Cellar"]),
                    .plugin(name: "Lint", capability: .buildTool()),
                ]
            )
        """.trimIndent()

        // Act
        val targets = SwiftManifest.targetsOf(manifest)

        // Assert
        assertThat(targets).containsExactly(
            SwiftTarget("Cellar", SwiftTargetKind.SOURCE, null),
            SwiftTarget("cellar-cli", SwiftTargetKind.SOURCE, "Sources/CLI"),
            SwiftTarget("CellarTests", SwiftTargetKind.TEST, null),
            SwiftTarget("Lint", SwiftTargetKind.PLUGIN, null)
        )
    }

    @Test
    fun `should take a name written after the dependencies of a target as its own`() {
        // Arrange
        val manifest = """.target(dependencies: [.product(name: "Logging", package: "swift-log")], name: "Cellar")"""

        // Act
        val targets = SwiftManifest.targetsOf(manifest)

        // Assert
        assertThat(targets.map { it.name }).containsExactly("Cellar")
    }

    @Test
    fun `should tell a manifest and a version-specific manifest from a source file`() {
        // Arrange
        val fileNames = listOf("Package.swift", "Package@swift-5.9.swift", "Packages.swift", "Creature.swift")

        // Act
        val manifests = fileNames.filter { SwiftManifest.isManifest(it) }

        // Assert
        assertThat(manifests).containsExactly("Package.swift", "Package@swift-5.9.swift")
    }
}
