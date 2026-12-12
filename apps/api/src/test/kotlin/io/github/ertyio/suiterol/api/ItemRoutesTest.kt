// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/** Spec 016 FR-001 to FR-008: the routes of the objects the scenarios do not cover, over the real composition. */
class ItemRoutesTest {
    private suspend fun HttpClient.json(
        method: String,
        url: String,
        body: String? = null,
    ): HttpResponse {
        val setup: io.ktor.client.request.HttpRequestBuilder.() -> Unit = {
            contentType(ContentType.Application.Json)
            if (body != null) setBody(body)
        }
        return when (method) {
            "POST" -> post(url, setup)
            "PUT" -> put(url, setup)
            "PATCH" -> patch(url, setup)
            "DELETE" -> delete(url, setup)
            else -> get(url, setup)
        }
    }

    private suspend fun HttpResponse.parsed(): JsonElement = Json.parseToJsonElement(bodyAsText())

    private fun JsonElement.text(key: String) = jsonObject.getValue(key).jsonPrimitive.content

    private fun withCampaign(block: suspend (HttpClient, String, String) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-item-routes")
        try {
            Composition(dataDir).use { composition ->
                val campaign =
                    composition.campaigns
                        .create("Objetos", null)
                        .id.value
                        .toString()
                testApplication {
                    application { apiModule(AppInfo("suite-rol-5e", "0"), gateway = composition) }
                    block(client, campaign, "/api/campaigns/$campaign")
                }
            }
        } finally {
            dataDir.toFile().deleteRecursively()
        }
    }

    private suspend fun HttpClient.createItem(
        base: String,
        name: String,
        extra: String = "",
    ): JsonElement {
        val response = json("POST", "$base/items", """{"name":"$name"$extra}""")
        assertEquals(HttpStatusCode.Created, response.status, response.bodyAsText())
        return response.parsed()
    }

    @Test
    fun `creates, reads, lists in order and patches an object, keeping the types in their spelling`() {
        withCampaign { client, _, base ->
            val tail = client.createItem(base, "Zafiro", ""","types":["RELIQUIA"]""")
            val head = client.createItem(base, "Águila de bronce", ""","types":["mágico","arma"],"secret":"s"""")
            assertEquals(
                listOf("reliquia"),
                tail.jsonObject
                    .getValue("types")
                    .jsonArray
                    .map { it.jsonPrimitive.content },
            )
            val listed = client.json("GET", "$base/items").parsed().jsonArray
            assertEquals(listOf("Águila de bronce", "Zafiro"), listed.map { it.text("name") })
            val id = head.text("id")
            val patched = client.json("PATCH", "$base/items/$id", """{"types":["Mágico"],"secret":null}""").parsed()
            assertEquals(
                listOf("mágico"),
                patched.jsonObject
                    .getValue("types")
                    .jsonArray
                    .map { it.jsonPrimitive.content },
            )
            assertTrue(patched.jsonObject["secret"] == null || patched.jsonObject["secret"].toString() == "null")
            assertEquals(patched.text("name"), client.json("GET", "$base/items/$id").parsed().text("name"))
        }
    }

    @Test
    fun `unknown objects and invalid fields are problems, and texts accept 10000 characters`() {
        withCampaign { client, _, base ->
            assertEquals(HttpStatusCode.NotFound, client.json("GET", "$base/items/${Uuid.random()}").status)
            assertEquals(HttpStatusCode.NotFound, client.json("GET", "$base/items/nope").status)
            assertEquals(HttpStatusCode.BadRequest, client.json("POST", "$base/items", """{"name":""}""").status)
            assertEquals(HttpStatusCode.NotFound, client.json("DELETE", "$base/items/${Uuid.random()}").status)
            assertEquals(
                HttpStatusCode.NotFound,
                client.json("GET", "$base/items/${Uuid.random()}/deletion-impact").status,
            )
            val id = client.createItem(base, "Aguja").text("id")
            val ok = client.json("PATCH", "$base/items/$id", """{"description":"${"a".repeat(10_000)}"}""")
            assertEquals(HttpStatusCode.OK, ok.status)
            val tooLong = client.json("PATCH", "$base/items/$id", """{"secret":"${"a".repeat(10_001)}"}""")
            assertEquals(HttpStatusCode.BadRequest, tooLong.status)
        }
    }

    @Test
    fun `suggests the seven starting types first and then the used ones`() {
        withCampaign { client, _, base ->
            client.createItem(base, "Aguja", ""","types":["zeta","reliquia"]""")
            val all =
                client
                    .json("GET", "$base/item-types")
                    .parsed()
                    .jsonArray
                    .map { it.jsonPrimitive.content }
            assertEquals(
                listOf("reliquia", "mágico", "mundano", "material", "arma", "documento", "tesoro", "zeta"),
                all,
            )
            val ma =
                client
                    .json(
                        "GET",
                        "$base/item-types?prefix=MA",
                    ).parsed()
                    .jsonArray
                    .map { it.jsonPrimitive.content }
            assertEquals(listOf("mágico", "material"), ma)
        }
    }

    @Test
    fun `the deletion impact counts mentions, free relations and information, and the delete keeps the information`() {
        withCampaign { client, _, base ->
            val item = client.createItem(base, "Aguja").text("id")
            val other = client.createItem(base, "Cofre").text("id")
            client.json("PATCH", "$base/items/$other", """{"description":"Guarda @[Aguja](entity:$item)"}""")
            client.json("POST", "$base/relations", """{"sourceId":"$item","targetId":"$other","label":"dentro de"}""")
            val info =
                client
                    .json("POST", "$base/information", """{"text":"Nadie la vio.","aboutEntityId":"$item"}""")
                    .parsed()
                    .text("id")

            val impact = client.json("GET", "$base/items/$item/deletion-impact").parsed()
            assertEquals("Aguja", impact.text("name"))
            val counts = impact.jsonObject.mapValues { it.value.jsonPrimitive.content }
            assertEquals("1", counts["mentions"])
            assertEquals("1", counts["freeRelations"])
            assertEquals("1", counts["informationItems"])

            assertEquals(HttpStatusCode.NoContent, client.json("DELETE", "$base/items/$item").status)
            assertEquals(HttpStatusCode.NotFound, client.json("GET", "$base/items/$item").status)
            assertEquals(HttpStatusCode.OK, client.json("GET", "$base/information/$info").status)
            val otherSheet = client.json("GET", "$base/items/$other").parsed()
            assertTrue("entity:$item" !in otherSheet.text("description"), "the mention became plain text")
            assertTrue("Aguja" in otherSheet.text("description"))
        }
    }
}
