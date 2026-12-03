// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-adapter")
}

// Applied by id: the plugin jar is on the build-logic classpath, not in the plugin repositories.
apply(plugin = "app.cash.sqldelight")

dependencies {
    api(libs.sqldelight.sqlite.driver)
    implementation(libs.sqlite.jdbc)
}

configure<app.cash.sqldelight.gradle.SqlDelightExtension> {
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
