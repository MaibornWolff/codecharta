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
    private val packages = DartPackages.of(pubspecs.keys.toList()) { pubspecs.getValue(it) }
    private val main = listOf("app", "lib", "main.dart")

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
