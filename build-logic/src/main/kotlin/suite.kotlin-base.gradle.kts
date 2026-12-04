// SPDX-License-Identifier: AGPL-3.0-or-later

import java.io.File

// Base of every Kotlin module: JDK 21 toolchain, JUnit + kotlin-test, ktlint, detekt, Kover report,
// dependency licence check.
plugins {
    kotlin("jvm")
    id("org.jlleitschuh.gradle.ktlint")
    id("io.gitlab.arturbosch.detekt")
    id("org.jetbrains.kotlinx.kover")
    id("suite.licences")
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

// Security constraints (spec 003): the ktlint tool brings an old logback; constraints only raise.
dependencies {
    constraints {
        add("ktlint", libs.findLibrary("constraint-logback-core").get()) { because("spec 003: ktlint brings 1.3.16") }
        add("ktlint", libs.findLibrary("constraint-logback-classic").get()) { because("spec 003: ktlint brings 1.3.16") }
    }
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    maxHeapSize = "512m" // the default (a quarter of the RAM) is unbounded for this suite; see gradle.properties
}

ktlint {
    version.set(libs.findVersion("ktlint").get().requiredVersion)
}

// Generated sources (SQLDelight, build info, ...) live under build/ and are not hand-written:
// keep them out of ktlint in every module. The source set includes them, so they are removed
// from the ktlint tasks' inputs. The filter captures only a String (configuration cache).
tasks.withType<org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask>().configureEach {
    val buildDirectory = project.layout.buildDirectory.get().asFile.path + File.separator
    exclude { it.file.path.startsWith(buildDirectory) }
}

detekt {
    buildUponDefaultConfig = true
}

// Coverage is report-only in M0 (thresholds come with M1a).
tasks.named("check") {
    dependsOn("koverXmlReport")
}
