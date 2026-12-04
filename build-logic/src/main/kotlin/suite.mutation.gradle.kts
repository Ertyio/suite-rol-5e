// SPDX-License-Identifier: AGPL-3.0-or-later

// Mutation testing with PIT, report mode only (TD-17, spec 001 §3): no thresholds, the results never
// fail the build; a broken setup (no target classes, no tests) still does. `pitest` is NOT wired into
// `check` (fast level, NFR-002); the root `mutationTest` task aggregates the modules that apply this plugin.
//
// ArcMutate (Kotlin-aware mutators and filters) is used only when a licence key is available:
//   1. a gitignored local file at the repository root: arcmutate-licence.txt or .arcmutate/licence.txt, or
//   2. the environment variable ARCMUTATE_LICENCE (CI secret, contents of the key); `scripts/test.sh mutation`
//      writes it to arcmutate-licence.txt (mode 600) when no key file exists, so ArcMutate finds it as a file.
// Without a key, plain PIT is tuned for Kotlin by excluding compiler-generated methods and calls.
// The key is never committed nor logged.
plugins {
    id("suite.kotlin-base")
    id("info.solidsoft.pitest")
}

val libs = the<VersionCatalogsExtension>().named("libs")

val arcmutateKeyFile: File? =
    listOf("arcmutate-licence.txt", ".arcmutate/licence.txt")
        .map { rootProject.layout.projectDirectory.file(it).asFile }
        .firstOrNull { it.isFile && it.length() > 0 }
val arcmutateKeyFromEnv: Provider<String> = providers.environmentVariable("ARCMUTATE_LICENCE").map { it.trim() }.orElse("")
val arcmutateEnabled = arcmutateKeyFile != null || arcmutateKeyFromEnv.get().isNotEmpty()

dependencies {
    // The `pitest` configuration is the PIT plugin classpath (the engine itself is added by the Gradle plugin).
    add("pitest", libs.findLibrary("pitest-junit5-plugin").get())
    if (arcmutateEnabled) {
        add("pitest", libs.findLibrary("arcmutate-pitest-kotlin").get())
    }
}

pitest {
    pitestVersion.set(libs.findVersion("pitest").get().requiredVersion)
    junit5PluginVersion.set(libs.findVersion("pitest-junit5").get().requiredVersion)
    targetClasses.set(setOf("io.github.ertyio.suiterol.*"))
    threads.set(2)
    outputFormats.set(setOf("HTML", "XML"))
    timestampedReports.set(false)
    failWhenNoMutations.set(true) // a wrong target or missing tests is a broken setup, not a result
    mutators.set(setOf("DEFAULTS"))
    if (arcmutateEnabled) {
        // ArcMutate reads its key itself (environment variable inherited by the PIT process, or its own
        // licence file lookup); this plugin only adds the ArcMutate dependency and feature.
        features.set(setOf("+kotlin"))
    } else {
        excludedMethods.set(setOf("equals", "hashCode", "toString", "copy", "component*"))
        avoidCallsTo.set(setOf("kotlin.jvm.internal", "kotlin.Intrinsics"))
    }
}

tasks.named("pitest") {
    // A module with no main Kotlin code (a domain module before its first class) has nothing to mutate, and
    // `failWhenNoMutations` would break `mutationTest`. A module WITH sources keeps the strict check (review F13).
    val mainKotlin = fileTree(layout.projectDirectory.dir("src/main")) { include("**/*.kt") }
    onlyIf("the module has main Kotlin sources") { !mainKotlin.isEmpty }
    val reportDir = layout.buildDirectory.dir("reports/pitest")
    val modulePath = project.path
    val engine = if (arcmutateEnabled) "PIT + ArcMutate" else "PIT"
    doLast {
        logger.lifecycle("Mutation report ($engine, $modulePath): ${reportDir.get().asFile}/index.html")
    }
}
