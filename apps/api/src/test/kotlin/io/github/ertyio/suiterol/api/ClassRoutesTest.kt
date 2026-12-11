// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.ertyio.suiterol.api

import io.github.ertyio.suiterol.rest.AppInfo
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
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
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

/** Spec 014 FR-014 to FR-020: the description and the specializations of classes, over the real composition. */
class ClassRoutesTest {
    private suspend fun HttpClient.json(
        method: String,
        url: String,
        body: String? = null,
    ): HttpResponse {
        val setup: HttpRequestBuilder.() -> Unit = {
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

    private fun JsonElement.hasNoDescription() = jsonObject["description"].let { it == null || it is JsonNull }

    private fun JsonElement.text(key: String) = jsonObject.getValue(key).jsonPrimitive.content

    private fun JsonElement.names(key: String) = jsonObject.getValue(key).jsonArray.map { it.text("name") }

    private fun withCampaign(block: suspend (HttpClient, String) -> Unit) {
        val dataDir = Files.createTempDirectory("suite-class-routes")
        try {
            Composition(dataDir).use { composition ->
                val campaign =
                    composition.campaigns
                        .create("Oficios", null)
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

    private suspend fun HttpClient.createClass(
        base: String,
        name: String,
    ): String {
        val response = json("POST", "$base/character-classes", """{"name":"$name"}""")
        assertEquals(HttpStatusCode.Created, response.status, response.bodyAsText())
        return response.parsed().text("id")
    }

    private suspend fun HttpClient.specialize(
        base: String,
        child: String,
        parent: String,
    ) = json("PUT", "$base/character-classes/$child/parents/$parent")

    @Test
    fun `the description is optional, patched, kept, cleared and limited to 10000 characters`() {
        withCampaign { client, base ->
            val id = client.createClass(base, "Herrero")
            assertTrue(client.json("GET", "$base/character-classes/$id").parsed().hasNoDescription())

            val set = client.json("PATCH", "$base/character-classes/$id", """{"description":"Templan el metal"}""")
            assertEquals(HttpStatusCode.OK, set.status)
            assertEquals("Templan el metal", set.parsed().text("description"))

            val renamed = client.json("PATCH", "$base/character-classes/$id", """{"name":"Herrero de Marea"}""")
            assertEquals("Templan el metal", renamed.parsed().text("description"))
            assertEquals("Herrero de Marea", renamed.parsed().text("name"))

            val empty = client.json("PATCH", "$base/character-classes/$id", "{}")
            assertEquals("Templan el metal", empty.parsed().text("description"))

            val max = client.json("PATCH", "$base/character-classes/$id", """{"description":"${"x".repeat(10_000)}"}""")
            assertEquals(HttpStatusCode.OK, max.status)
            val long =
                client.json(
                    "PATCH",
                    "$base/character-classes/$id",
                    """{"description":"${"x".repeat(10_001)}"}""",
                )
            assertEquals(HttpStatusCode.BadRequest, long.status)
            val error =
                long
                    .parsed()
                    .jsonObject
                    .getValue("errors")
                    .jsonArray
                    .single()
            assertEquals("description", error.text("field"))
            assertEquals("too-long", error.text("code"))

            val cleared = client.json("PATCH", "$base/character-classes/$id", """{"description":null}""")
            assertTrue(cleared.parsed().hasNoDescription())
            assertEquals("Herrero de Marea", cleared.parsed().text("name"))
        }
    }

    @Test
    fun `a description is searchable and a class without one is found by its name only`() {
        withCampaign { client, base ->
            val id = client.createClass(base, "Herrero")
            client.json("PATCH", "$base/character-classes/$id", """{"description":"Templan con canciones"}""")
            val found =
                client
                    .json("GET", "$base/search?q=canciones")
                    .parsed()
                    .jsonObject
                    .getValue("results")
                    .jsonArray
            assertEquals(listOf("CHARACTER_CLASS"), found.map { it.text("type") })
            assertEquals("description", found.single().text("matchedField"))
        }
    }

    @Test
    fun `several parents, the same pair again, and the lineage with every ancestor and descendant`() {
        withCampaign { client, base ->
            val smith = client.createClass(base, "Herrero")
            val engraver = client.createClass(base, "Grabador")
            val echoForger = client.createClass(base, "Forjador de ecos")
            assertEquals(HttpStatusCode.NoContent, client.specialize(base, echoForger, smith).status)
            assertEquals(HttpStatusCode.NoContent, client.specialize(base, echoForger, engraver).status)
            assertEquals(HttpStatusCode.NoContent, client.specialize(base, echoForger, smith).status)

            val lineage = client.json("GET", "$base/character-classes/$echoForger/specializations").parsed()
            assertEquals(listOf("Grabador", "Herrero"), lineage.names("parents"))
            assertEquals(emptyList(), lineage.names("specializations"))
            assertEquals(
                setOf(smith, engraver),
                lineage.jsonObject
                    .getValue("ancestorIds")
                    .jsonArray
                    .map { it.jsonPrimitive.content }
                    .toSet(),
            )
            assertEquals(
                0,
                lineage.jsonObject
                    .getValue("descendantIds")
                    .jsonArray.size,
            )

            val ofSmith = client.json("GET", "$base/character-classes/$smith/specializations").parsed()
            assertEquals(listOf("Forjador de ecos"), ofSmith.names("specializations"))
            assertEquals(
                listOf(echoForger),
                ofSmith.jsonObject.getValue("descendantIds").jsonArray.map {
                    it.jsonPrimitive.content
                },
            )

            val rows = client.json("GET", "$base/relations").parsed()
            assertEquals(
                listOf("SPECIALIZES", "SPECIALIZES"),
                rows.jsonArray.flatMap { it.jsonObject.getValue("typed").jsonArray }.map { it.text("kind") },
            )
        }
    }

    @Test
    fun `a cycle is a conflict that names the classes in order and leaves the links as they were`() {
        withCampaign { client, base ->
            val smith = client.createClass(base, "Herrero")
            val echoForger = client.createClass(base, "Forjador de ecos")
            val metallurgist = client.createClass(base, "Metalúrgico")
            client.specialize(base, echoForger, smith)
            client.specialize(base, smith, metallurgist)

            val itself = client.specialize(base, smith, smith)
            assertEquals(HttpStatusCode.Conflict, itself.status)
            assertTrue(itself.parsed().text("type").endsWith("specialization-cycle"))
            assertEquals(listOf("Herrero", "Herrero"), itself.parsed().names("cycle"))

            val indirect = client.specialize(base, metallurgist, echoForger)
            assertEquals(HttpStatusCode.Conflict, indirect.status)
            val body = indirect.parsed()
            assertEquals(
                409,
                body.jsonObject
                    .getValue("status")
                    .jsonPrimitive.int,
            )
            assertEquals(listOf("Metalúrgico", "Forjador de ecos", "Herrero", "Metalúrgico"), body.names("cycle"))
            assertEquals(
                listOf(metallurgist, echoForger, smith, metallurgist),
                body.jsonObject
                    .getValue("cycle")
                    .jsonArray
                    .map { it.text("id") },
            )
            val lineage = client.json("GET", "$base/character-classes/$metallurgist/specializations").parsed()
            assertEquals(emptyList(), lineage.names("parents"))
            assertEquals(listOf("Herrero"), lineage.names("specializations"))
        }
    }

    @Test
    fun `unknown classes, malformed ids and an absent link are not found`() {
        withCampaign { client, base ->
            val smith = client.createClass(base, "Herrero")
            val elira = client.json("POST", "$base/npcs", """{"name":"Elira"}""").parsed().text("id")
            assertEquals(HttpStatusCode.NotFound, client.specialize(base, smith, Uuid.random().toString()).status)
            assertEquals(HttpStatusCode.NotFound, client.specialize(base, Uuid.random().toString(), smith).status)
            assertEquals(HttpStatusCode.NotFound, client.specialize(base, smith, elira).status)
            assertEquals(HttpStatusCode.NotFound, client.specialize(base, smith, "nope").status)
            assertEquals(
                HttpStatusCode.NotFound,
                client.json("DELETE", "$base/character-classes/$smith/parents/${Uuid.random()}").status,
            )
            assertEquals(
                HttpStatusCode.NotFound,
                client.json("GET", "$base/character-classes/${Uuid.random()}/specializations").status,
            )
            assertEquals(
                HttpStatusCode.NotFound,
                client.json("GET", "$base/character-classes/nope/specializations").status,
            )
        }
    }

    @Test
    fun `removing a specialization leaves both classes and removing it again is not found`() {
        withCampaign { client, base ->
            val smith = client.createClass(base, "Herrero")
            val echoForger = client.createClass(base, "Forjador de ecos")
            client.specialize(base, echoForger, smith)
            assertEquals(
                HttpStatusCode.NoContent,
                client.json("DELETE", "$base/character-classes/$echoForger/parents/$smith").status,
            )
            assertEquals(
                HttpStatusCode.NotFound,
                client.json("DELETE", "$base/character-classes/$echoForger/parents/$smith").status,
            )
            assertEquals(
                2,
                client
                    .json("GET", "$base/character-classes")
                    .parsed()
                    .jsonArray.size,
            )
            assertEquals(
                emptyList(),
                client
                    .json("GET", "$base/relations")
                    .parsed()
                    .jsonArray
                    .toList(),
            )
        }
    }

    @Test
    fun `the deletion impact counts specializations and information items and deleting keeps the items`() {
        withCampaign { client, base ->
            val artisan = client.createClass(base, "Artesano")
            val smith = client.createClass(base, "Herrero")
            val echoForger = client.createClass(base, "Forjador de ecos")
            client.specialize(base, smith, artisan)
            client.specialize(base, echoForger, smith)
            val item =
                client
                    .json(
                        "POST",
                        "$base/information",
                        """{"text":"Los herreros no firman"}""",
                    ).parsed()
                    .text("id")
            assertEquals(HttpStatusCode.NoContent, client.json("PUT", "$base/information/$item/about/$smith").status)

            val impact = client.json("GET", "$base/character-classes/$smith/deletion-impact").parsed()
            val links = impact.jsonObject.getValue("links")
            assertEquals(
                2,
                links.jsonObject
                    .getValue("specializations")
                    .jsonPrimitive.int,
            )
            assertEquals(
                1,
                links.jsonObject
                    .getValue("informationItems")
                    .jsonPrimitive.int,
            )

            assertEquals(HttpStatusCode.NoContent, client.json("DELETE", "$base/character-classes/$smith").status)
            val lineage = client.json("GET", "$base/character-classes/$echoForger/specializations").parsed()
            assertEquals(emptyList(), lineage.names("parents"))
            assertEquals(
                emptyList(),
                client
                    .json(
                        "GET",
                        "$base/character-classes/$artisan/specializations",
                    ).parsed()
                    .names("specializations"),
            )
            assertEquals(HttpStatusCode.OK, client.json("GET", "$base/information/$item").status)
            assertEquals(
                0,
                client
                    .json("GET", "$base/information/$item")
                    .parsed()
                    .jsonObject
                    .getValue("about")
                    .jsonArray.size,
            )
        }
    }
}
