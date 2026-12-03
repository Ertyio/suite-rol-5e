// SPDX-License-Identifier: AGPL-3.0-or-later

// "check" at the root runs the checks of every module and of the included build-logic (TestKit tests).
tasks.register("check") {
    group = "verification"
    description = "Runs the checks of every module and of the included build-logic."
    dependsOn(subprojects.filter { it.buildFile.exists() }.map { "${it.path}:check" })
    dependsOn(gradle.includedBuild("build-logic").task(":check"))
}

// Dependency licence check and its fixtures (FR-015): config/licences/.
apply(from = "config/licences/licences.gradle.kts")
