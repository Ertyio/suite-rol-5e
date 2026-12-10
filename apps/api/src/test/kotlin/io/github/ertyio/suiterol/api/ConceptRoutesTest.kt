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

/** Spec 014 FR-001 to FR-012: the routes of the world concepts, over the real composition. */
class ConceptRoutesTest {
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
        val dataDir = Files.createTempDirectory("suite-concept-routes")
        try {
            Composition(dataDir).use { composition ->
                val campaign =
                    composition.campaigns
                        .create("Conceptos", null)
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

    private suspend fun HttpClient.createConcept(
        base: String,
        name: String,
        extra: String = "",
    ): JsonElement {
        val response = json("POST", "$base/concepts", """{"name":"$name"$extra}""")
        assertEquals(HttpStatusCode.Created, response.status, response.bodyAsText())
        return response.parsed()
    }

    @Test
    fun `creates, reads, lists in order, patches and keeps the types in their spelling`() {
        withCampaign { client, _, base ->
            val zeta = client.createConcept(base, "Zafiro")
            val elfico = client.createConcept(base, "Élfico")
            assertEquals(
                emptyList(),
                zeta.jsonObject
                    .getValue("types")
                    .jsonArray
                    .toList(),
            )
            val id = elfico.text("id")

            val patched =
                client.json(
                    "PATCH",
                    "$base/concepts/$id",
                    """{"types":["IDIOMA","Lengua Arcana"],"description":"Hablado en la costa","secret":"Clave"}""",
                )
            assertEquals(HttpStatusCode.OK, patched.status)
            val body = patched.parsed()
            assertEquals(
                listOf("idioma", "Lengua Arcana"),
                body.jsonObject.getValue("types").jsonArray.map {
                    it.jsonPrimitive.content
                },
            )
            assertEquals("Clave", body.text("secret"))
            assertTrue(body.text("createdAt").isNotBlank() && body.text("updatedAt").isNotBlank())

            val read = client.json("GET", "$base/concepts/$id").parsed()
            assertEquals("Hablado en la costa", read.text("description"))

            val list = client.json("GET", "$base/concepts").parsed().jsonArray
            assertEquals(listOf("Élfico", "Zafiro"), list.map { it.text("name") })
            assertEquals(
                listOf("idioma", "Lengua Arcana"),
                list[0].jsonObject.getValue("types").jsonArray.map {
                    it.jsonPrimitive.content
                },
            )
        }
    }

    @Test
    fun `a repeated name is a conflict with its matches unless the disambiguator tells them apart`() {
        withCampaign { client, _, base ->
            client.createConcept(base, "Común")
            val again = client.json("POST", "$base/concepts", """{"name":"común"}""")
            assertEquals(HttpStatusCode.Conflict, again.status)
            val problem = again.parsed()
            assertTrue(problem.text("type").endsWith("duplicate-name"))
            assertEquals(
                1,
                problem.jsonObject
                    .getValue("matches")
                    .jsonArray.size,
            )
            val other = client.json("POST", "$base/concepts", """{"name":"común","disambiguator":"de los enanos"}""")
            assertEquals(HttpStatusCode.Created, other.status)
        }
    }

    @Test
    fun `unknown concepts and invalid fields are problems`() {
        withCampaign { client, _, base ->
            assertEquals(HttpStatusCode.NotFound, client.json("GET", "$base/concepts/${Uuid.random()}").status)
            assertEquals(HttpStatusCode.NotFound, client.json("GET", "$base/concepts/nope").status)
            assertEquals(HttpStatusCode.BadRequest, client.json("POST", "$base/concepts", """{"name":""}""").status)
            assertEquals(HttpStatusCode.NotFound, client.json("DELETE", "$base/concepts/${Uuid.random()}").status)
            assertEquals(
                HttpStatusCode.NotFound,
                client.json("GET", "$base/concepts/${Uuid.random()}/deletion-impact").status,
            )
        }
    }

    @Test
    fun `suggests the ten starting types first and then the used ones`() {
        withCampaign { client, _, base ->
            val id = client.createConcept(base, "Escudo").text("id")
            client.json("PATCH", "$base/concepts/$id", """{"types":["Heráldica","material"]}""")
            val all =
                client
                    .json("GET", "$base/concept-types")
                    .parsed()
                    .jsonArray
                    .map { it.jsonPrimitive.content }
            assertEquals(
                listOf(
                    "idioma",
                    "cultura",
                    "pueblo",
                    "material",
                    "doctrina",
                    "tradición",
                    "tecnología",
                    "historia",
                    "criatura",
                    "fenómeno",
                    "Heráldica",
                ),
                all,
            )
            val filtered =
                client
                    .json(
                        "GET",
                        "$base/concept-types?prefix=h",
                    ).parsed()
                    .jsonArray
                    .map { it.jsonPrimitive.content }
            assertEquals(listOf("historia", "Heráldica"), filtered)
        }
    }

    @Test
    fun `search finds a concept by its type, filters by type and the campaign counts concepts`() {
        withCampaign { client, campaign, base ->
            val id = client.createConcept(base, "Lengua de las Mareas").text("id")
            client.json("PATCH", "$base/concepts/$id", """{"types":["idioma"],"secret":"Cifrado antiguo"}""")
            val found =
                client
                    .json("GET", "$base/search?q=idioma")
                    .parsed()
                    .jsonObject
                    .getValue("results")
                    .jsonArray
            assertEquals(listOf("WORLD_CONCEPT"), found.map { it.text("type") })
            assertEquals("tags", found.single().text("matchedField"))
            val filtered = client.json("GET", "$base/search?q=lengua&type=WORLD_CONCEPT").parsed()
            assertEquals(
                1,
                filtered.jsonObject
                    .getValue("results")
                    .jsonArray.size,
            )
            val none = client.json("GET", "$base/search?q=lengua&type=NPC").parsed()
            assertEquals(
                0,
                none.jsonObject
                    .getValue("results")
                    .jsonArray.size,
            )
            val secret =
                client
                    .json("GET", "$base/search?q=cifrado")
                    .parsed()
                    .jsonObject
                    .getValue("results")
                    .jsonArray
            assertEquals("secret", secret.single().text("matchedField"))

            val campaignBody = client.json("GET", "/api/campaigns/$campaign").parsed()
            val contents = campaignBody.jsonObject.getValue("contents").jsonObject
            assertEquals(1, contents.getValue("worldConcepts").jsonPrimitive.int)
            assertEquals(0, contents.getValue("characterClasses").jsonPrimitive.int)
        }
    }

    @Test
    fun `a block of a concept accepts 20000 characters and rejects more, while other texts keep 10000`() {
        withCampaign { client, _, base ->
            val id = client.createConcept(base, "Lengua").text("id")
            val ok = client.json("PUT", "$base/common-knowledge/blocks/$id", """{"text":"${"x".repeat(20_000)}"}""")
            assertEquals(HttpStatusCode.OK, ok.status)
            val tooLong =
                client.json(
                    "PUT",
                    "$base/common-knowledge/blocks/$id",
                    """{"text":"${"x".repeat(20_001)}"}""",
                )
            assertEquals(HttpStatusCode.BadRequest, tooLong.status)
            val description = client.json("PATCH", "$base/concepts/$id", """{"description":"${"x".repeat(10_001)}"}""")
            assertEquals(HttpStatusCode.BadRequest, description.status)
            val block = client.json("GET", "$base/common-knowledge/blocks/$id").parsed()
            assertEquals(20_000, block.text("text").length)
            assertEquals("WORLD_CONCEPT", block.jsonObject.getValue("source").text("type"))
        }
    }

    @Test
    fun `the deletion impact counts mentions, free relations, items and copies, and the delete keeps the items`() {
        withCampaign { client, _, base ->
            val concept = client.createConcept(base, "Lengua").text("id")
            val other = client.createConcept(base, "Cultura costera").text("id")
            val pc = client.json("POST", "$base/player-characters", """{"name":"Kael"}""").parsed().text("id")
            client.json("PATCH", "$base/concepts/$other", """{"description":"Habla @[Lengua](entity:$concept)"}""")
            client.json(
                "POST",
                "$base/relations",
                """{"sourceId":"$concept","targetId":"$other","label":"usada por"}""",
            )
            val item =
                client.json(
                    "POST",
                    "$base/information",
                    """{"text":"Nadie la escribe.","aboutEntityId":"$concept"}""",
                )
            val itemId = item.parsed().text("id")
            client.json("PUT", "$base/common-knowledge/blocks/$concept", """{"text":"Se habla en la costa."}""")
            client.json("POST", "$base/common-knowledge/copies", """{"sourceId":"$concept","pcIds":["$pc"]}""")

            val impact = client.json("GET", "$base/concepts/$concept/deletion-impact").parsed()
            assertEquals("Lengua", impact.text("name"))
            assertEquals(
                1,
                impact.jsonObject
                    .getValue("mentionedIn")
                    .jsonPrimitive.int,
            )
            assertEquals(
                1,
                impact.jsonObject
                    .getValue("commonKnowledgeCopies")
                    .jsonPrimitive.int,
            )
            val links = impact.jsonObject.getValue("links").jsonObject
            assertEquals(1, links.getValue("about").jsonPrimitive.int)
            assertEquals(1, links.getValue("freeRelations").jsonPrimitive.int)

            assertEquals(HttpStatusCode.NoContent, client.json("DELETE", "$base/concepts/$concept").status)
            assertEquals(HttpStatusCode.NotFound, client.json("GET", "$base/concepts/$concept").status)
            assertEquals(HttpStatusCode.OK, client.json("GET", "$base/information/$itemId").status)
            val otherSheet = client.json("GET", "$base/concepts/$other").parsed()
            assertTrue("entity:$concept" !in otherSheet.text("description"), "the mention became plain text")
            assertTrue("Lengua" in otherSheet.text("description"))
            val copies = client.json("GET", "$base/player-characters/$pc/common-knowledge").parsed()
            assertTrue("Se habla en la costa." in copies.toString())
        }
    }
}
