// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.acceptance-tests")
}

dependencies {
    testImplementation(project(":apps:api"))
    testImplementation(project(":adapters:rest"))
    testImplementation(libs.ktor.client.cio)
    testImplementation(libs.kotlinx.serialization.json)
}

