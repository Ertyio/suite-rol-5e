// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-adapter")
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlin.serialization)
}

// Compiler extension that turns the KDoc of the routes into OpenAPI metadata (TD-10).
ktor {
    openApi {
        enabled = true
    }
}

dependencies {
    implementation(project(":core:entity-graph"))
    implementation(project(":core:campaign"))
    implementation(project(":features:locations"))
    implementation(project(":features:npcs"))
    implementation(project(":features:links"))
    implementation(project(":features:player-characters"))
    implementation(project(":features:organizations"))
    implementation(project(":features:search"))
    implementation(project(":features:information"))
    api(libs.ktor.server.core)
    api(libs.ktor.server.routing.openapi)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.server.content.negotiation)
    testImplementation(libs.ktor.serialization.kotlinx.json)
}
