// SPDX-License-Identifier: AGPL-3.0-or-later

// Base of every Kotlin module: JDK 21 toolchain, JUnit + kotlin-test, ktlint, detekt, Kover report.
plugins {
    kotlin("jvm")
    id("org.jlleitschuh.gradle.ktlint")
    id("io.gitlab.arturbosch.detekt")
    id("org.jetbrains.kotlinx.kover")
}

val libs = the<VersionCatalogsExtension>().named("libs")

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation(platform(libs.findLibrary("junit-bom").get()))
    testImplementation(libs.findLibrary("junit-jupiter").get())
    testImplementation(libs.findLibrary("kotlin-test-junit5").get())
    testRuntimeOnly(libs.findLibrary("junit-platform-launcher").get())
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

ktlint {
    version.set(libs.findVersion("ktlint").get().requiredVersion)
}

detekt {
    buildUponDefaultConfig = true
}

// Coverage is report-only in M0 (thresholds come with M1a).
tasks.named("check") {
    dependsOn("koverXmlReport")
}
