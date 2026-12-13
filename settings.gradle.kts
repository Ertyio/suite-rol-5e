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

// One include line per module (M0 modules, then core/* and features/* from spec 004).
include(
    ":core:entity-graph",
    ":core:campaign",
    ":features:locations",
    ":features:npcs",
    ":features:links",
    ":features:player-characters",
    ":features:organizations",
    ":features:concepts",
    ":features:items",
    ":features:search",
    ":features:information",
    ":features:character-classes",
    ":features:knowledge",
    ":features:images",
    ":features:portability",
    ":apps:api",
    ":adapters:rest",
    ":adapters:persistence-sqlite",
    ":adapters:markdown",
    ":adapters:files",
    ":tools:campaign-packages",
    ":tests:acceptance",
    ":tests:architecture",
)
