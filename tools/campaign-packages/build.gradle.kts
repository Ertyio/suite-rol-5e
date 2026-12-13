// SPDX-License-Identifier: AGPL-3.0-or-later

// Test campaigns (spec 018): the unpacked campaign "La Costa Rota", its packer and the generator of synthetic
// campaigns. A development tool: no production module depends on it (NFR-001, checked by the architecture tests), and
// its production code depends on no other module, so a package built here is written as an outsider would write it.
plugins {
    id("suite.kotlin-base")
}

dependencies {
    // The tests read the YAML headers with the application's own reader (test classpath only).
    testImplementation(project(":adapters:markdown"))
    testImplementation(project(":features:portability"))
}

tasks.withType<Test>().configureEach {
    // The content is written after the tests (T04): the folder may not exist yet, so its files are declared through a
    // file tree, which is empty when the folder is missing, instead of a directory input, which would fail.
    val campaign = layout.projectDirectory.dir("la-costa-rota")
    systemProperty("suiterol.testCampaignDir", campaign.asFile.absolutePath)
    inputs
        .files(fileTree(campaign))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("testCampaign")
}
