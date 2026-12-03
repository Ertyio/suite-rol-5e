// SPDX-License-Identifier: AGPL-3.0-or-later

pluginManagement {
    includeBuild("build-logic")
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "suite-rol-5e"

// Every M0 module. core/* and features/* modules are added by M1a: one include line each.
include(
    ":apps:api",
    ":adapters:rest",
    ":adapters:persistence-sqlite",
    ":tests:acceptance",
    ":tests:architecture",
)
