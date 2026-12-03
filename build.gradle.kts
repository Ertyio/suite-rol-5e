// SPDX-License-Identifier: AGPL-3.0-or-later

// "check" at the root runs the checks of every module and of the included build-logic (TestKit tests).
tasks.register("check") {
    group = "verification"
    description = "Runs the checks of every module and of the included build-logic."
    dependsOn(subprojects.filter { it.buildFile.exists() }.map { "${it.path}:check" })
    dependsOn(gradle.includedBuild("build-logic").task(":check"))
}

// Mutation testing, report mode (TD-17): PIT in the modules that apply suite.mutation; StrykerJS is
// run separately (`npm run mutation`). Deliberately not part of "check". Aggregate of the `pitest` tasks.
tasks.register("mutationTest") {
    group = "verification"
    description = "Runs PIT in every module that applies suite.mutation (report mode, no thresholds)."
    subprojects {
        pluginManager.withPlugin("info.solidsoft.pitest") {
            this@register.dependsOn("$path:pitest")
        }
    }
}

// Dependency licence check and its fixtures (FR-015): config/licences/.
apply(from = "config/licences/licences.gradle.kts")
