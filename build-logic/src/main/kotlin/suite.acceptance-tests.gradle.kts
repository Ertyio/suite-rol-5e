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

// The `.feature` files are read by Cucumber from the project directory at run time: without declaring them,
// editing a scenario leaves `test` UP-TO-DATE / FROM-CACHE (review F2).
tasks.withType<Test>().configureEach {
    inputs
        .dir(layout.projectDirectory.dir("features"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("features")
}

// The expected version is read independently of the application (review F5): from the root gradle.properties.
tasks.withType<Test>().configureEach {
    val rootProperties = isolated.rootProject.projectDirectory.file("gradle.properties")
    inputs.file(rootProperties).withPathSensitivity(PathSensitivity.NONE).withPropertyName("rootGradleProperties")
    systemProperty("suiterol.gradleProperties", rootProperties.asFile.absolutePath)
}
