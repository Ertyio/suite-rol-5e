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

// `-PacceptanceTags=<expr>` runs only the matching scenarios (scripts/test.sh acceptance --tags; process audit,
// 2026-12-11). JUnit Platform reads the system property before junit-platform.properties, so the filter of that
// file (`not @ui and not @pending`) is repeated here. The value is a task input: a filtered run is never reused
// as a full one.
val acceptanceTags = providers.gradleProperty("acceptanceTags")
tasks.withType<Test>().configureEach {
    if (acceptanceTags.isPresent) {
        systemProperty("cucumber.filter.tags", "(${acceptanceTags.get()}) and not @ui and not @pending")
    }
}

// The expected version is read independently of the application (review F5): from the root gradle.properties.
tasks.withType<Test>().configureEach {
    val rootProperties = isolated.rootProject.projectDirectory.file("gradle.properties")
    inputs.file(rootProperties).withPathSensitivity(PathSensitivity.NONE).withPropertyName("rootGradleProperties")
    systemProperty("suiterol.gradleProperties", rootProperties.asFile.absolutePath)
}
