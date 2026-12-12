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

// The compiler extension infers request bodies and query parameters by following calls into other files
// (e.g. InformationBody.kt). An incremental compile of a routes file alone drops that metadata, and
// openApiUpdate then writes a contract without them. Always compile this module in full.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    incremental = false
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
    implementation(project(":features:portability"))
    api(libs.ktor.server.core)
    api(libs.ktor.server.routing.openapi)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.server.content.negotiation)
    testImplementation(libs.ktor.serialization.kotlinx.json)
}
