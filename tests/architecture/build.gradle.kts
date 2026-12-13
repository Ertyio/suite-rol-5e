// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-base")
}

dependencies {
    testImplementation(libs.konsist)
}

// Konsist resolves paths from the repository root; the violating fixtures live outside every
// compiled source set (src/fixtures) so they never reach production or break `check`.
tasks.withType<Test>().configureEach {
    systemProperty("suiterol.repoRoot", rootDir.absolutePath)
    val fixtures = layout.projectDirectory.dir("src/fixtures")
    systemProperty("suiterol.fixturesDir", fixtures.asFile.absolutePath)

    // The rules read files outside this project's source sets, so they must be declared inputs: otherwise
    // Gradle reports the task UP-TO-DATE / FROM-CACHE when only production sources change (review F1).
    // These are the roots ArchitectureRulesTest scans (`src/main` of core, features, adapters, apps).
    listOf("core", "features", "adapters", "apps").forEachIndexed { index, root ->
        val sources =
            fileTree(rootDir.resolve(root)) {
                include("**/src/main/**")
                exclude("**/build/**")
            }
        inputs.files(sources).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("productionSources$index")
    }
    inputs.dir(fixtures).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("fixtures")
    val fixturesOk = layout.projectDirectory.dir("src/fixtures-ok")
    inputs.dir(fixturesOk).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("fixturesOk")

    // NFR-001 of spec 018: ToolsIndependenceTest reads the build files of the production roots and its own fixtures.
    val toolsFixtures = layout.projectDirectory.dir("src/fixtures-tools")
    systemProperty("suiterol.toolsFixturesDir", toolsFixtures.asFile.absolutePath)
    inputs.dir(toolsFixtures).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("toolsFixtures")
    listOf("core", "features", "adapters", "apps").forEachIndexed { index, root ->
        val buildFiles =
            fileTree(rootDir.resolve(root)) {
                include("**/build.gradle.kts")
                exclude("**/build/**")
            }
        inputs.files(buildFiles).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("buildFiles$index")
    }
    inputs
        .file(
            rootDir.resolve("settings.gradle.kts"),
        ).withPathSensitivity(PathSensitivity.NONE)
        .withPropertyName("settings")
    inputs
        .files(
            fileTree(rootDir.resolve("tools")) {
                include("*/build.gradle.kts")
            },
        ).withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("toolsBuildFiles")
}
