// SPDX-License-Identifier: AGPL-3.0-or-later

// core/* modules (ADR-0002, "Gobierno de core"): frozen public API dump and a MODULE.md contract.
plugins {
    id("suite.kotlin-domain")
    id("org.jetbrains.kotlinx.binary-compatibility-validator")
}

val checkModuleContract = tasks.register("checkModuleContract") {
    group = "verification"
    description = "Fails when the module has no MODULE.md (ADR-0002)."
    val moduleFile = layout.projectDirectory.file("MODULE.md")
    val modulePath = project.path
    doLast {
        check(moduleFile.asFile.isFile) {
            "Module $modulePath has no MODULE.md: core modules must document responsibility, API, " +
                "out of scope and allowed dependencies (ADR-0002)."
        }
    }
}

tasks.named("check") {
    dependsOn(checkModuleContract)
}
