// SPDX-License-Identifier: AGPL-3.0-or-later

// Cucumber-JVM acceptance module (TD-16): runs on the JUnit Platform.
plugins {
    id("suite.kotlin-base")
}

val libs = the<VersionCatalogsExtension>().named("libs")

dependencies {
    testImplementation(platform(libs.findLibrary("cucumber-bom").get()))
    testImplementation(libs.findLibrary("cucumber-java").get())
    testImplementation(libs.findLibrary("cucumber-junit-platform-engine").get())
    testImplementation(libs.findLibrary("junit-platform-suite").get())
}
