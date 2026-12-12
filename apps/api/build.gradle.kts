// SPDX-License-Identifier: AGPL-3.0-or-later

plugins {
    id("suite.ktor-app")
    id("suite.mutation")
}

// Mutation testing (report mode) only on the configuration resolution, not on the server (spec 001 T10).
pitest {
    targetClasses.set(
        setOf(
            "io.github.ertyio.suiterol.api.AppConfig*",
            "io.github.ertyio.suiterol.api.ConfigException",
            "io.github.ertyio.suiterol.api.OperatingSystem*",
        ),
    )
    targetTests.set(setOf("io.github.ertyio.suiterol.api.ConfigTest"))
}

application {
    mainClass.set("io.github.ertyio.suiterol.api.MainKt")
}

dependencies {
    implementation(project(":adapters:rest"))
    implementation(project(":adapters:persistence-sqlite"))
    implementation(project(":adapters:markdown"))
    implementation(project(":adapters:files"))
    implementation(project(":core:entity-graph"))
    implementation(project(":core:campaign"))
    implementation(project(":features:locations"))
    implementation(project(":features:npcs"))
    implementation(project(":features:links"))
    implementation(project(":features:player-characters"))
    implementation(project(":features:organizations"))
    implementation(project(":features:concepts"))
    implementation(project(":features:items"))
    implementation(project(":features:search"))
    implementation(project(":features:information"))
    implementation(project(":features:character-classes"))
    implementation(project(":features:knowledge"))
    implementation(project(":features:images"))
    implementation(project(":features:portability"))
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.kotlinx.serialization.json)
    runtimeOnly(libs.logback.classic)

    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.server.routing.openapi)
    testImplementation(libs.json.schema.validator)
}

// build-info.properties: the project version is injected at build time (single source: gradle.properties).
tasks.processResources {
    val appVersion = project.version.toString()
    inputs.property("version", appVersion)
    filesMatching("build-info.properties") {
        expand("version" to appVersion)
    }
}

// Frontend (FR-009): web/dist is packaged as the classpath folder `web/` only when it exists,
// so the backend build never depends on npm. `scripts/test.sh e2e` builds the web app first.
val webDist = rootProject.layout.projectDirectory.dir("web/dist")
if (webDist.asFile.isDirectory) {
    tasks.processResources {
        from(webDist) { into("web") }
    }
}

// OpenAPI contract (FR-011): generated from the routes, committed as openapi/openapi.json.
val openApiFile = rootProject.layout.projectDirectory.file("openapi/openapi.json")
val openApiGenerated = layout.buildDirectory.file("openapi/openapi.json")

val openApiGenerate =
    tasks.register<JavaExec>("openApiGenerate") {
        description = "Generates the OpenAPI document from the routes into the build directory."
        group = "openapi"
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass.set("io.github.ertyio.suiterol.api.OpenApiToolKt")
        inputs.files(sourceSets.test.get().runtimeClasspath)
        outputs.file(openApiGenerated)
        args("generate", openApiGenerated.get().asFile.absolutePath)
    }

val openApiUpdate =
    tasks.register<Copy>("openApiUpdate") {
        description = "Rewrites openapi/openapi.json from the routes."
        group = "openapi"
        from(openApiGenerate)
        into(openApiFile.asFile.parentFile)
    }

val openApiCheck =
    tasks.register<JavaExec>("openApiCheck") {
        description = "Fails when openapi/openapi.json differs from the document generated from the routes."
        group = "openapi"
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass.set("io.github.ertyio.suiterol.api.OpenApiToolKt")
        inputs.files(sourceSets.test.get().runtimeClasspath)
        inputs.file(openApiFile).optional()
        args("check", openApiFile.asFile.absolutePath)
    }

tasks.named("check") {
    dependsOn(openApiCheck)
}

// Format documents (spec 013 FR-012): `format/v2/FORMATO.md` and `format/v2/esquema.json` are generated from the real
// contributors, committed, and drift-checked like the OpenAPI contract. `format/v1/` is frozen: it is the history of
// format 1 and nothing generates or checks it any more (spec 014 FR-021).
val formatFolder = rootProject.layout.projectDirectory.dir("format/v2")

val formatUpdate =
    tasks.register<JavaExec>("formatUpdate") {
        description = "Rewrites format/v2/FORMATO.md and format/v2/esquema.json from the contributors."
        group = "format"
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass.set("io.github.ertyio.suiterol.api.FormatToolKt")
        inputs.files(sourceSets.test.get().runtimeClasspath)
        outputs.dir(formatFolder)
        args("generate", formatFolder.asFile.absolutePath)
    }

val formatCheck =
    tasks.register<JavaExec>("formatCheck") {
        description = "Fails when the files of format/v2 differ from the ones generated from the contributors."
        group = "format"
        classpath = sourceSets.test.get().runtimeClasspath
        mainClass.set("io.github.ertyio.suiterol.api.FormatToolKt")
        inputs.files(sourceSets.test.get().runtimeClasspath)
        inputs.dir(formatFolder).optional()
        args("check", formatFolder.asFile.absolutePath)
    }

tasks.named("check") {
    dependsOn(formatCheck)
}
