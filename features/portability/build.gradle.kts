// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-domain")
}

dependencies {
    api(project(":core:entity-graph"))
    api(project(":core:campaign"))
    implementation(libs.kotlinx.serialization.json)

    // The engine is tested with the real YAML and zip adapters (they depend on this module for their ports, which is
    // not a cycle: only the test classpath of this module sees them) and with fake contributors.
    testImplementation(project(":adapters:markdown"))
    testImplementation(project(":adapters:files"))
}
