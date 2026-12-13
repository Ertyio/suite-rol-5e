// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Spec 018 FR-011: the minimal package written in `FORMATO.md`, without ids or dates, imports with no issue. */
class MinimalPackageTest {
    private val document =
        Path
            .of(System.getProperty("user.dir"))
            .resolve("../../$FORMAT_DIR/FORMATO.md")
            .normalize()
            .readText()

    private val files: Map<String, String> =
        Regex("### `([^`]+)`\n\n```markdown\n(.*?)\n```", RegexOption.DOT_MATCHES_ALL)
            .findAll(document.substringAfter("\n## Un paquete mínimo\n"))
            .associate { it.groupValues[1] to it.groupValues[2] + "\n" }

    @Test
    fun `it has no ids or dates and shows a mention, an alias, a secret and a quantity`() {
        assertContains(files.keys, "Campaña.md")
        val text = files.values.joinToString("\n")
        assertFalse(Regex("(?m)^[ -]*(id|creado|modificado):").containsMatchIn(text), "ids or dates in the example")
        for (piece in listOf("](../pnjs/", "{.alias}", "## Secreto (solo DM)", "cantidad: 2.5")) {
            assertContains(text, piece)
        }
    }

    @Test
    fun `it is checked with no error and no warning, and imports`() {
        val bytes = PortabilityFixtures.zipOf(files.mapValues { it.value.encodeToByteArray() })
        val dataDir = Files.createTempDirectory("suite-portability-minimal")
        try {
            Composition(dataDir).use { composition ->
                testApplication {
                    application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                    val check = client.postPackage("/api/campaigns/import/check", bytes)
                    assertEquals(HttpStatusCode.OK, check.status, check.bodyAsText())
                    val report: JsonObject = Json.parseToJsonElement(check.bodyAsText()).jsonObject
                    assertEquals(emptyList(), report.getValue("errors").jsonArray.toList())
                    assertEquals(emptyList(), report.getValue("warnings").jsonArray.toList())
                    val imported = client.postPackage("/api/campaigns/import", bytes)
                    assertEquals(HttpStatusCode.Created, imported.status, imported.bodyAsText())
                }
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }
}
