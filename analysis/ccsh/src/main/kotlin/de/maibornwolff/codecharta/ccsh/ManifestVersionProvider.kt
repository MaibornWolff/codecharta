package de.maibornwolff.codecharta.ccsh

import picocli.CommandLine

@SuppressWarnings("kotlin:S6516") // Not possible to use a lambda here, because picocli expects a class type
object ManifestVersionProvider : CommandLine.IVersionProvider {
    override fun getVersion(): Array<String> {
        val ccshPackage = ManifestVersionProvider::class.java.`package`
        return arrayOf(
            ccshPackage.implementationTitle + "\n" +
                "version \"" + ccshPackage.implementationVersion + "\"\n" +
                "Copyright(c) 2024, MaibornWolff GmbH"
        )
    }
}
