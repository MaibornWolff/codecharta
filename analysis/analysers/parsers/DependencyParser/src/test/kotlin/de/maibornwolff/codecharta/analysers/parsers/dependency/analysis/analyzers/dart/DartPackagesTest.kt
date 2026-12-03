package de.maibornwolff.codecharta.analysers.parsers.dependency.analysis.analyzers.dart

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DartPackagesTest {
    private val files = setOf(
        listOf("app", "lib", "main.dart"),
        listOf("app", "lib", "src", "dice.dart"),
        listOf("packages", "core", "lib", "core.dart"),
        listOf("legacy", "core", "lib", "core.dart"),
        listOf("shared.dart")
    )
    private val pubspecs = mapOf(
        listOf("app", "pubspec.yaml") to "name: app\n",
        listOf("packages", "core", "pubspec.yaml") to "name: core\ndependencies:\n  collection: ^1.18.0\n",
        listOf("legacy", "core", "pubspec.yaml") to "name: core\n",
        listOf("broken", "pubspec.yaml") to "name: [unclosed"
    )
    private val packages = DartPackages.of(pubspecs.keys.toList()) { pubspecs[it] }
    private val main = listOf("app", "lib", "main.dart")

    private fun packagesWith(vararg otherFiles: Pair<List<String>, String>): DartPackages {
        val texts = pubspecs + otherFiles
        return DartPackages.of(texts.keys.filter { it.last() == DartPackages.PUBSPEC }) { texts[it] }
    }

    @Test
    fun `should resolve a relative uri against the folder of the writing file`() {
        // Act
        val file = packages.fileOf("src/../src/./dice.dart", main, files)

        // Assert
        assertThat(file).containsExactly("app", "lib", "src", "dice.dart")
    }

    @Test
    fun `should resolve a package uri to the lib folder of the package of that name`() {
        // Act
        val file = packages.fileOf("package:app/src/dice.dart", listOf("app", "lib", "other.dart"), files)

        // Assert
        assertThat(file).containsExactly("app", "lib", "src", "dice.dart")
    }

    @Test
    fun `should take the package nearest to the writing file of several with one name`() {
        // Act
        val fromPackages = packages.fileOf("package:core/core.dart", listOf("packages", "app", "lib", "a.dart"), files)
        val fromLegacy = packages.fileOf("package:core/core.dart", listOf("legacy", "app", "lib", "a.dart"), files)

        // Assert
        assertThat(fromPackages).containsExactly("packages", "core", "lib", "core.dart")
        assertThat(fromLegacy).containsExactly("legacy", "core", "lib", "core.dart")
    }

    @Test
    fun `should take the package a path dependency of the writing package names over the nearest one`() {
        // Arrange
        val withPath = packagesWith(listOf("app", "pubspec.yaml") to "name: app\ndependencies:\n  core:\n    path: ../legacy/core\n")

        // Act
        val file = withPath.fileOf("package:core/core.dart", main, files)

        // Assert
        assertThat(file).containsExactly("legacy", "core", "lib", "core.dart")
    }

    @Test
    fun `should let pubspec overrides win over dependency overrides and those over a path dependency`() {
        // Arrange
        val pubspec = "name: app\ndependencies:\n  core:\n    path: ../packages/core\n" +
            "dependency_overrides:\n  core:\n    path: ../legacy/core\n"
        val overridden = packagesWith(listOf("app", "pubspec.yaml") to pubspec)
        val overriddenTwice = packagesWith(
            listOf("app", "pubspec.yaml") to pubspec,
            listOf("app", "pubspec_overrides.yaml") to "dependency_overrides:\n  core:\n    path: ../packages/core\n"
        )

        // Act
        val byOverride = overridden.fileOf("package:core/core.dart", main, files)
        val byOverridesFile = overriddenTwice.fileOf("package:core/core.dart", main, files)

        // Assert
        assertThat(byOverride).containsExactly("legacy", "core", "lib", "core.dart")
        assertThat(byOverridesFile).containsExactly("packages", "core", "lib", "core.dart")
    }

    @Test
    fun `should let the package config of the package or a folder above decide alone`() {
        // Arrange
        val config = """
            {"configVersion": 2, "packages": [
              {"name": "core", "rootUri": "../legacy/core", "packageUri": "lib/"},
              {"name": "app", "rootUri": "../app", "packageUri": "lib/src/"},
              {"name": "dice", "rootUri": "file:///home/me/.pub-cache/hosted/pub.dev/dice-1.0.0", "packageUri": "lib/"}
            ]}
        """
        val configured = packagesWith(
            listOf("app", "pubspec.yaml") to "name: app\ndependencies:\n  core:\n    path: ../packages/core\n",
            listOf("shared", "pubspec.yaml") to "name: shared\n",
            listOf(".dart_tool", "package_config.json") to config
        )

        // Act
        val core = configured.fileOf("package:core/core.dart", main, files)
        val own = configured.fileOf("package:app/dice.dart", main, files)
        val outside = configured.fileOf("package:dice/dice.dart", main, files)
        val unlisted = configured.fileOf("package:shared/shared.dart", main, files + listOf(listOf("shared", "lib", "shared.dart")))

        // Assert
        assertThat(core).containsExactly("legacy", "core", "lib", "core.dart")
        assertThat(own).containsExactly("app", "lib", "src", "dice.dart")
        assertThat(outside).isNull()
        assertThat(unlisted).isNull()
    }

    @Test
    fun `should fall back to the nearest package for a dependency given by version`() {
        // Arrange
        val hosted = packagesWith(listOf("legacy", "app", "pubspec.yaml") to "name: game\ndependencies:\n  core: ^1.0.0\n")

        // Act
        val file = hosted.fileOf("package:core/core.dart", listOf("legacy", "app", "lib", "a.dart"), files)

        // Assert
        assertThat(file).containsExactly("legacy", "core", "lib", "core.dart")
    }

    @Test
    fun `should mean no file for a platform library, an outside package or another scheme`() {
        // Arrange
        val uris = listOf("dart:async", "package:flutter/material.dart", "https://example.com/a.dart")

        // Act
        val meant = uris.map { packages.fileOf(it, main, files) }

        // Assert
        assertThat(meant).containsOnlyNulls()
    }

    @Test
    fun `should mean no file for a relative uri that leaves the analysis root or names no analysed file`() {
        // Act
        val leaving = packages.fileOf("../../../outside.dart", main, files)
        val missing = packages.fileOf("missing.dart", main, files)

        // Assert
        assertThat(leaving).isNull()
        assertThat(missing).isNull()
    }
}
