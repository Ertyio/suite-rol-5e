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
}
