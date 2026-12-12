// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.sqldelight")
}

dependencies {
    implementation(project(":core:entity-graph"))
    implementation(project(":core:campaign"))
    implementation(project(":features:locations"))
    implementation(project(":features:npcs"))
    implementation(project(":features:links"))
    implementation(project(":features:player-characters"))
    implementation(project(":features:organizations"))
    implementation(project(":features:concepts"))
    implementation(project(":features:items"))
    implementation(project(":features:search"))
    implementation(project(":features:information"))
    implementation(project(":features:character-classes"))
    implementation(project(":features:knowledge"))
    implementation(project(":features:images"))
    api(libs.sqldelight.sqlite.driver)
    implementation(libs.sqlite.jdbc)
}

sqldelight {
    databases {
        create("SuiteDatabase") {
            packageName.set("io.github.ertyio.suiterol.adapters.persistencesqlite")
            // 1.sqm is the source of truth for the schema; migrations are never edited once published.
            srcDirs.setFrom("src/main/sqldelight")
            deriveSchemaFromMigrations.set(true)
            verifyMigrations.set(true)
        }
    }
}
