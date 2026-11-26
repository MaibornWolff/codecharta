dependencies {
    implementation(project(":model"))
    implementation(project(":dialogProvider"))
    implementation(project(":analysers:AnalyserInterface"))
    implementation(project(":analysers:filters:MergeFilter"))

    implementation(libs.picocli)
    implementation(libs.gson)
    implementation(libs.kotter)
    implementation(libs.kotter.test)

    implementation(project(":treeSitterExcavationSite"))

    implementation(libs.kasechange)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.snakeyaml)

    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
