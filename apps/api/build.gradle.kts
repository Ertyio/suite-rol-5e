// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.ktor-app")
}

application {
    mainClass.set("io.github.ertyio.suiterol.api.MainKt")
}

dependencies {
    implementation(project(":adapters:rest"))
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    runtimeOnly(libs.logback.classic)
}

// build-info.properties: the project version is injected at build time (single source: gradle.properties).
tasks.processResources {
    val appVersion = project.version.toString()
    inputs.property("version", appVersion)
    filesMatching("build-info.properties") {
        expand("version" to appVersion)
    }
}
