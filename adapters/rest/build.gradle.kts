// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.kotlin-adapter")
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.ktor.server.core)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.server.content.negotiation)
    testImplementation(libs.ktor.serialization.kotlinx.json)
}
