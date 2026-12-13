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

// The command line of the module (Cli.kt): both tasks run the same main class and always run (no outputs declared,
// and `upToDateWhen` says it out loud). Properties are read at configuration time, which the configuration cache
// accepts: it stores them as inputs.
val cliMain = "io.github.ertyio.suiterol.tools.campaignpackages.CliKt"

tasks.register<JavaExec>("packTestCampaign") {
    group = "test campaigns"
    description = "Packs la-costa-rota/ into build/packages/la-costa-rota.zip and prints what it holds."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set(cliMain)
    val folder =
        layout.projectDirectory
            .dir("la-costa-rota")
            .asFile.absolutePath
    val target =
        layout.buildDirectory
            .file("packages/la-costa-rota.zip")
            .get()
            .asFile.absolutePath
    args("pack", folder, target)
    outputs.upToDateWhen { false }
}

tasks.register<JavaExec>("generateCampaign") {
    group = "test campaigns"
    description =
        "Generates a synthetic campaign: -Pprofile=small|medium|large -Pseed=42 -Pcounts=pnjs=300,objetos=50 " +
        "-Pout=<path> -Poverwrite=true"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set(cliMain)
    val profile = providers.gradleProperty("profile").getOrElse("small")
    val seed = providers.gradleProperty("seed").getOrElse("42")
    val counts = providers.gradleProperty("counts").getOrElse("")
    val overwrite = providers.gradleProperty("overwrite").getOrElse("false")
    // A relative -Pout starts at the repository root; the default is inside the build folder of this module.
    val target =
        providers
            .gradleProperty("out")
            .map {
                rootProject.layout.projectDirectory
                    .file(it)
                    .asFile.absolutePath
            }.orElse(
                layout.buildDirectory
                    .file("packages/${profile.lowercase()}-$seed.zip")
                    .map { it.asFile.absolutePath },
            ).get()
    args("generate", profile, seed, counts, target, overwrite)
    outputs.upToDateWhen { false }
}
