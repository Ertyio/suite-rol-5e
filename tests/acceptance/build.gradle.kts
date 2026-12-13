// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.acceptance-tests")
}

dependencies {
    testImplementation(project(":apps:api"))
    testImplementation(project(":adapters:rest"))
    testImplementation(libs.ktor.client.cio)
    testImplementation(libs.kotlinx.serialization.json)

    // Spec 018: the packages of the test campaign and of the generator, and the reader of YAML headers that the
    // round trip compares them with.
    testImplementation(project(":tools:campaign-packages"))
    testImplementation(project(":adapters:markdown"))
    testImplementation(project(":features:portability"))
}

// The unpacked test campaign is read at run time, like `features/`: its files are inputs of the tests. A file tree
// is empty while the folder does not exist yet (T04), which a directory input would not allow.
tasks.withType<Test>().configureEach {
    val campaign = rootProject.layout.projectDirectory.dir("tools/campaign-packages/la-costa-rota")
    systemProperty("suiterol.testCampaignDir", campaign.asFile.absolutePath)
    inputs
        .files(fileTree(campaign))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("testCampaign")
}
