// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.openapi.OpenApiDoc
import io.ktor.openapi.OpenApiInfo
import io.ktor.server.routing.openapi.plus
import io.ktor.server.routing.routingRoot
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import java.nio.file.Files
import java.nio.file.Path
import kotlin.system.exitProcess

/** Contract file and task names, repeated in every failure message (FR-011). */
const val CONTRACT_FILE = "openapi/openapi.json"
const val UPDATE_TASK = "openApiUpdate"

private val contractJson =
    Json {
        prettyPrint = true
        prettyPrintIndent = "  "
        encodeDefaults = false
    }

/** Builds the OpenAPI document from the real routes of [apiModule], deterministic (no timestamps). */
fun generateOpenApi(): String {
    var document: OpenApiDoc? = null
    // The routes only need a gateway to be built; it is never called, so its data folder stays empty.
    val dataDir = Files.createTempDirectory("suite-rol-5e-openapi")
    Composition(dataDir).use { composition ->
        testApplication {
            application {
                apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition)
                document =
                    OpenApiDoc(info = OpenApiInfo("Suite rol 5e API", "1.0.0")) +
                    routingRoot.descendants().asSequence()
            }
            startApplication()
        }
    }
    dataDir.toFile().deleteRecursively()
    return contractJson.encodeToString(OpenApiDoc.serializer(), checkNotNull(document)) + "\n"
}

/** Returns null when [committed] equals [generated]; otherwise the message that makes `openApiCheck` fail. */
fun openApiDrift(
    committed: String?,
    generated: String,
): String? =
    when {
        committed == null -> {
            "$CONTRACT_FILE is missing. Run ./gradlew $UPDATE_TASK and commit the result."
        }

        committed != generated -> {
            "$CONTRACT_FILE is out of date with the routes (contract drift). " +
                "Run ./gradlew $UPDATE_TASK and commit the result."
        }

        else -> {
            null
        }
    }

/** Entry point of the Gradle tasks: `generate <output>` writes the document, `check <committed>` compares it. */
fun main(args: Array<String>) {
    val path = Path.of(args[1])
    val generated = generateOpenApi()
    when (args[0]) {
        "generate" -> {
            Files.createDirectories(path.parent)
            Files.writeString(path, generated)
        }

        "check" -> {
            val committed = if (Files.exists(path)) Files.readString(path) else null
            openApiDrift(committed, generated)?.let {
                System.err.println(it)
                exitProcess(1)
            }
        }

        else -> {
            error("Unknown command ${args[0]}")
        }
    }
}
