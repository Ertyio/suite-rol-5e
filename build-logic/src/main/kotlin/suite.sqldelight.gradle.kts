// SPDX-License-Identifier: AGPL-3.0-or-later

// Adapters that own a SQLDelight database (ADR-0010). Only adapters/persistence-sqlite may use it
// (Konsist rule, FR-014). The plugin jar is on the build-logic classpath (it embeds the Kotlin
// Gradle plugin, which must be loaded once), so it is applied here by id without a version.
plugins {
    id("suite.kotlin-adapter")
    id("app.cash.sqldelight")
}
