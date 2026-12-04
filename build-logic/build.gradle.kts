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

// Security constraints (spec 003): raise transitive libraries of the plugin classpath. Constraints only raise.
dependencies {
    constraints {
        implementation(libs.constraint.freemarker) { because("spec 003: Kover brings 2.3.32 (vulnerable)") }
        implementation(libs.constraint.jackson.core) { because("spec 003: Ktor plugin (jib) brings 2.21.1") }
        implementation(libs.constraint.jackson.databind) { because("spec 003: Ktor plugin (jib) brings 2.21.1") }
        implementation(libs.constraint.guava) { because("spec 003: Ktor plugin (jib) brings 32.1.2-jre") }
        implementation(libs.constraint.plexus.utils) { because("spec 003: Ktor plugin (shadow) brings 4.0.2") }
        implementation(libs.constraint.log4j.api) { because("spec 003: Ktor plugin (shadow) brings 2.25.1") }
        implementation(libs.constraint.log4j.core) { because("spec 003: Ktor plugin (shadow) brings 2.25.1") }
    }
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
