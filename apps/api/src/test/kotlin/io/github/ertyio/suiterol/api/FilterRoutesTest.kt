// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 017 FR-019, FR-022, FR-024: what the scenarios of `filters.feature` do not cover of the filter routes. */
class FilterRoutesTest {
    private fun withCampaign(block: suspend (HttpClient, String) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-filter-routes")
        try {
            Composition(dataDir).use { composition ->
                val campaign =
                    composition.campaigns
                        .create("Filtros", null)
                        .id.value
                        .toString()
                testApplication {
                    application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                    block(client, "/api/campaigns/$campaign")
                }
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private suspend fun HttpClient.create(
        url: String,
        body: String,
    ): HttpResponse =
        post(url) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }

    private suspend fun HttpResponse.parsed(): JsonElement = Json.parseToJsonElement(bodyAsText())

    private fun JsonElement.names() =
        jsonArray.map {
            it.jsonObject
                .getValue("name")
                .jsonPrimitive.content
        }

    @Test
    fun `value is refused without exactly one entity type that has types or roles`() {
        withCampaign { client, base ->
            val refused =
                listOf(
                    "q=a&value=x",
                    "q=a&type=INFORMATION&value=x",
                    "q=a&type=NPC&type=ORGANIZATION&value=x",
                    "q=a&type=NPC&type=RELATION&value=x",
                    "q=a&type=RELATION&value=x",
                )
            for (query in refused) {
                val response = client.get("$base/search?$query")
                assertEquals(HttpStatusCode.BadRequest, response.status, query)
                assertEquals(
                    "value",
                    response
                        .parsed()
                        .jsonObject
                        .getValue("errors")
                        .jsonArray
                        .single()
                        .jsonObject
                        .getValue("field")
                        .jsonPrimitive.content,
                    query,
                )
            }
        }
    }

    @Test
    fun `the values route refuses a missing, unknown or unclassified type`() {
        withCampaign { client, base ->
            for (query in listOf("", "?type=NOPE", "?type=INFORMATION", "?type=CHARACTER_CLASS")) {
                assertEquals(
                    HttpStatusCode.BadRequest,
                    client.get("$base/classification-values$query").status,
                    query,
                )
            }
            val ok = client.get("$base/classification-values?type=ITEM")
            assertEquals(HttpStatusCode.OK, ok.status)
            assertEquals(
                "TYPE",
                ok
                    .parsed()
                    .jsonObject
                    .getValue("kind")
                    .jsonPrimitive.content,
            )
        }
    }

    @Test
    fun `the locations list keeps the tree without value and is flat and alphabetical with it`() {
        withCampaign { client, base ->
            val coast =
                client
                    .create("$base/locations", """{"name":"La Costa Rota","types":["región"]}""")
                    .parsed()
                    .jsonObject
                    .getValue("id")
                    .jsonPrimitive.content
            client.create("$base/locations", """{"name":"Puerto Gris","parentId":"$coast","types":["puerto"]}""")
            client.create("$base/locations", """{"name":"Atalaya","parentId":"$coast","types":["Puerto"]}""")
            val tree = client.get("$base/locations").parsed()
            assertEquals(listOf("La Costa Rota"), tree.names())
            val flat = client.get("$base/locations?value=PUERTO").parsed()
            assertEquals(listOf("Atalaya", "Puerto Gris"), flat.names())
            assertEquals(
                listOf(0, 0),
                flat.jsonArray.map {
                    it.jsonObject
                        .getValue("children")
                        .jsonArray.size
                },
            )
            assertEquals(emptyList(), client.get("$base/locations?value=nada").parsed().names())
        }
    }
}
