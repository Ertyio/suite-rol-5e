// SPDX-License-Identifier: AGPL-3.0-or-later

// Dependency licence check of a Kotlin/JVM module (FR-015, ADR-0008 and its amendment), applied by
// suite.kotlin-base: `licenceCheck` walks the resolved runtimeClasspath and testRuntimeClasspath, reads the
// POM of every external module and applies the allowlists in <root>/config/licences. Wired into `check`.
// The rules' own fixtures are JUnit tests of build-logic (LicenceFixturesTest).
import io.github.ertyio.suiterol.buildlogic.licences.DependencyGraphs
import io.github.ertyio.suiterol.buildlogic.licences.LicenceCheckTask

val licenceRulesDir = isolated.rootProject.projectDirectory.dir("config/licences")

// Sample projects (TestKit) have no rules: the check exists only where the repository's rules do.
if (licenceRulesDir.asFile.isDirectory) {
    val runtimeRoot = configurations.named("runtimeClasspath").flatMap { it.incoming.resolutionResult.rootComponent }
    val testRoot = configurations.named("testRuntimeClasspath").flatMap { it.incoming.resolutionResult.rootComponent }
    val dependencyHandler = dependencies
    val modulePath = project.path
    val pomFiles =
        runtimeRoot.zip(testRoot) { runtime, test ->
            (DependencyGraphs.modules(runtime) + DependencyGraphs.modules(test)).map(DependencyGraphs::key)
        }.map { ids -> DependencyGraphs.poms(dependencyHandler, ids) }

    val licenceCheck =
        tasks.register<LicenceCheckTask>("licenceCheck") {
            group = "verification"
            description = "Fails when a dependency has a licence outside the allowlist or an unknown licence (FR-015)."
            rulesDir.set(licenceRulesDir)
            projectPath.set(modulePath)
            reportFile.set(layout.buildDirectory.file("reports/licences/licences.tsv"))
            // The graphs are not declared as inputs (they are not hashable): always run, it is cheap.
            outputs.upToDateWhen { false }
            testOnlyModule.set(modulePath.startsWith(":tests:"))
            runtimeGraph.set(runtimeRoot)
            testGraph.set(testRoot)
            poms.set(pomFiles)
        }
    tasks.named("check") { dependsOn(licenceCheck) }
}
