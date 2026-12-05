// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-adapter")
}

dependencies {
    implementation(project(":core:entity-graph"))
    implementation(project(":features:information"))
    implementation(project(":features:search"))
    implementation(libs.commonmark)
}
