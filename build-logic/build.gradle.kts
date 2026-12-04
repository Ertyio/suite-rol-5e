// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    `kotlin-dsl`
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.kotlin.serialization.plugin)
    implementation(libs.ktor.gradle.plugin)
    implementation(libs.ktlint.gradle.plugin)
    implementation(libs.detekt.gradle.plugin)
    implementation(libs.kover.gradle.plugin)
    implementation(libs.bcv.gradle.plugin)
    implementation(libs.sqldelight.gradle.plugin)
    implementation(libs.pitest.gradle.plugin)
}

// TestKit tests of the convention plugins (spec 001 T06).
dependencies {
    testImplementation(gradleTestKit())
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test.junit5)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    maxHeapSize = "512m"
    // Licence rules and fixtures (FR-015) live in the repository, outside this included build.
    val licencesDir = layout.projectDirectory.dir("../config/licences")
    inputs.dir(licencesDir).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("licences")
    systemProperty("licences.dir", licencesDir.asFile.absolutePath)
    useJUnitPlatform()
}
